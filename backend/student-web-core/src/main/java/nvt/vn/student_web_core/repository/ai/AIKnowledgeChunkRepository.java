
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIKnowledgeChunk;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AIKnowledgeChunkRepository
        extends JpaRepository<AIKnowledgeChunk, Long> {

    // Lấy tất cả Chunk của một tài liệu
    List<AIKnowledgeChunk> findByDocument_DocumentIdOrderByChunkIndexAsc(
            Long documentId
    );

    // Tìm Chunk theo ID
    Optional<AIKnowledgeChunk> findByChunkId(Long chunkId);

    // Tìm Chunk theo vector ID
    Optional<AIKnowledgeChunk> findByVectorId(String vectorId);

    // Đếm số Chunk của tài liệu
    long countByDocument_DocumentId(Long documentId);

    // Xóa toàn bộ Chunk thuộc tài liệu
    void deleteByDocument_DocumentId(Long documentId);

    List<AIKnowledgeChunk> findByDocument_DocumentId(Long documentId);
}
