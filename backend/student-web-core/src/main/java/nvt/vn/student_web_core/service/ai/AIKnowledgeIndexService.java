package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;
import nvt.vn.student_web_core.model.ai.AIKnowledgeChunk;
import nvt.vn.student_web_core.model.ai.AIKnowledgeDocument;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeChunkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AIKnowledgeIndexService {

    private final AIKnowledgeChunkRepository chunkRepository;
    private final AIEmbeddingService embeddingService;
    private final QdrantService qdrantService;

    /**
     * Đưa một đoạn tài liệu đã được duyệt vào Qdrant.
     */
    public void indexChunk(Long chunkId) {

        // 1. Lấy đoạn văn bản từ MySQL
        AIKnowledgeChunk chunk = chunkRepository.findById(chunkId)
                .orElseThrow(() -> new RuntimeException(
                        "Không tìm thấy knowledge chunk: " + chunkId));

        AIKnowledgeDocument document = chunk.getDocument();

        // 2. Chỉ lập chỉ mục tài liệu đã được duyệt
        if (document.getStatus() != AIKnowledgeStatus.PROCESSING
                && document.getStatus() != AIKnowledgeStatus.APPROVED) {

            throw new IllegalStateException(
                    "Tài liệu phải ở trạng thái PROCESSING hoặc APPROVED"
            );
        }

        // 3. Tạo embedding từ nội dung chunk
        List<Float> vector = embeddingService.generateEmbedding(
                chunk.getContent()
        );

        // 4. Lưu vector và metadata vào Qdrant
        qdrantService.saveVector(
                chunk.getChunkId(),
                document.getDocumentId(),
                vector,
                document.getCategory(),
                chunk.getPageNumber()
        );

        // 5. Lưu ID vector vào MySQL để quản lý
        chunk.setVectorId(chunk.getChunkId().toString());
        chunkRepository.save(chunk);
    }

    // Lập chỉ mục tất cả chunk của một tài liệu
    public void indexDocument(Long documentId) {

        List<AIKnowledgeChunk> chunks =
                chunkRepository.findByDocument_DocumentId(documentId);

        if (chunks.isEmpty()) {
            throw new IllegalStateException(
                    "Tài liệu chưa có nội dung chunk để lập chỉ mục"
            );
        }

        for (AIKnowledgeChunk chunk : chunks) {
            indexChunk(chunk.getChunkId());
        }
    }
}