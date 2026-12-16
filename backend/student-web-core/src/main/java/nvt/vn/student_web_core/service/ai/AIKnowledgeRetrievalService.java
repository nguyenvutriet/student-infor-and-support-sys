
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;
import nvt.vn.student_web_core.model.ai.AIKnowledgeChunk;

import nvt.vn.student_web_core.repository.ai.AIKnowledgeChunkRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AIKnowledgeRetrievalService {

    private final AIEmbeddingService embeddingService;
    private final QdrantService qdrantService;
    private final AIKnowledgeChunkRepository chunkRepository;

    /**
     * Tìm kiếm các đoạn tài liệu liên quan đến câu hỏi.
     */
    @Transactional(readOnly = true)
    public List<RetrievedChunk> retrieve(
            String question,
            int topK
    ) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Câu hỏi không được để trống"
            );
        }

        if (topK < 1) {
            throw new IllegalArgumentException(
                    "topK phải lớn hơn 0"
            );
        }

        question = question.trim();

        // 1. Chuyển câu hỏi thành vector
        List<Float> queryVector =
                embeddingService.generateEmbedding(question);

        // 2. Tìm kiếm trong Qdrant
        // Lấy nhiều hơn topK để bù kết quả không hợp lệ
        List<QdrantService.QdrantSearchResult> searchResults =
                qdrantService.searchSimilarVectors(
                        queryVector,
                        topK * 3
                );

        if (searchResults == null || searchResults.isEmpty()) {
            return List.of();
        }

        // 3. Lấy danh sách chunkId
        List<Long> chunkIds = searchResults.stream()
                .map(QdrantService.QdrantSearchResult::getChunkId)
                .filter(id -> id != null)
                .distinct()
                .toList();

        if (chunkIds.isEmpty()) {
            return List.of();
        }

        // 4. Truy vấn chunk từ MySQL
        Iterable<AIKnowledgeChunk> chunks =
                chunkRepository.findAllById(chunkIds);

        Map<Long, AIKnowledgeChunk> chunkMap = new HashMap<>();

        for (AIKnowledgeChunk chunk : chunks) {
            chunkMap.put(chunk.getChunkId(), chunk);
        }

        // 5. Ghép kết quả theo thứ tự Qdrant
        List<RetrievedChunk> retrievedChunks = new ArrayList<>();

        Set<Long> processedChunkIds = new HashSet<>();

        for (QdrantService.QdrantSearchResult result : searchResults) {

            Long chunkId = result.getChunkId();

            if (chunkId == null) {
                continue;
            }

            // Tránh xử lý trùng chunk
            if (!processedChunkIds.add(chunkId)) {
                continue;
            }

            AIKnowledgeChunk chunk = chunkMap.get(chunkId);

            if (chunk == null || chunk.getDocument() == null) {
                continue;
            }

            // 6. Chỉ lấy tài liệu đã được duyệt
            if (chunk.getDocument().getStatus()
                    != AIKnowledgeStatus.APPROVED) {
                continue;
            }

            // 7. Tạo kết quả truy xuất
            retrievedChunks.add(new RetrievedChunk(
                    chunk.getChunkId(),
                    chunk.getDocument().getDocumentId(),
                    chunk.getContent(),
                    chunk.getPageNumber(),
                    result.getScore(),
                    retrievedChunks.size() + 1
            ));

            if (retrievedChunks.size() >= topK) {
                break;
            }
        }

        return retrievedChunks;
    }

    /**
     * Dữ liệu một đoạn tài liệu được truy xuất.
     */
    public record RetrievedChunk(
            Long chunkId,
            Long documentId,
            String content,
            Integer pageNumber,
            float relevanceScore,
            int sourceOrder
    ) {
    }
}
