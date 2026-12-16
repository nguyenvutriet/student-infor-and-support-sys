
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.ai.AIKnowledgeChunk;
import nvt.vn.student_web_core.model.ai.AIKnowledgeDocument;
import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;
import lombok.extern.slf4j.Slf4j;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeChunkRepository;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeDocumentRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIKnowledgeDocumentProcessingService {

    private final AIKnowledgeDocumentRepository documentRepository;
    private final AIKnowledgeChunkRepository chunkRepository;

    private final AITextExtractionService extractionService;
    private final AIChunkingService chunkingService;
    private final AIKnowledgeIndexService indexService;
    private final QdrantService qdrantService;

    /**
     * Xử lý tài liệu đã được Admin chuyển sang PROCESSING.
     */
    public void processDocument(Long documentId) {

        AIKnowledgeDocument document = documentRepository
                .findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài liệu: " + documentId
                ));

        if (document.getStatus() != AIKnowledgeStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Tài liệu phải ở trạng thái PROCESSING"
            );
        }

        try {
            // 1. Trích xuất nội dung từ Cloudinary
            String content = extractionService.extractText(
                    document.getFileUrl(),
                    document.getFileType()
            );

            if (content == null || content.isBlank()) {
                throw new IllegalStateException(
                        "Không trích xuất được nội dung từ tài liệu"
                );
            }

            // 2. Chia nội dung thành chunk
            List<String> contents =
                    chunkingService.splitIntoChunks(content);

            if (contents == null || contents.isEmpty()) {
                throw new IllegalStateException(
                        "Không có nội dung để tạo Knowledge Chunk"
                );
            }

            // 3. Tạo chunk mới
            List<AIKnowledgeChunk> chunks = new java.util.ArrayList<>();

            for (int i = 0; i < contents.size(); i++) {

                AIKnowledgeChunk chunk = new AIKnowledgeChunk();

                chunk.setDocument(document);
                chunk.setChunkIndex(i + 1);
                chunk.setContent(contents.get(i));
                chunk.setPageNumber(null);

                chunks.add(chunk);
            }

            // 4. Lưu chunk vào MySQL
            List<AIKnowledgeChunk> savedChunks =
                    chunkRepository.saveAll(chunks);

            // 5. Tạo embedding và lưu vector vào Qdrant
            for (AIKnowledgeChunk chunk : savedChunks) {
                indexService.indexChunk(chunk.getChunkId());
            }

            // 6. Chỉ APPROVED khi toàn bộ quá trình thành công
            document.setStatus(AIKnowledgeStatus.APPROVED);
            documentRepository.save(document);

        } catch (Exception e) {
            log.error("========== AI DOCUMENT PROCESSING FAILED ==========");
            log.error("Document ID: {}", documentId);
            log.error("File name: {}", document.getFileName());
            log.error("Error message: {}", e.getMessage());
            log.error("Full exception:", e);

            document.setStatus(AIKnowledgeStatus.FAILED);
            documentRepository.save(document);

            throw new IllegalStateException(
                    "Xử lý tài liệu thất bại: " + e.getMessage(), e
            );
        }
    }
}
