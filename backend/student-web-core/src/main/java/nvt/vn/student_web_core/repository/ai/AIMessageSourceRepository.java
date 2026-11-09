
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIMessageSource;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AIMessageSourceRepository
        extends JpaRepository<AIMessageSource, Long> {

    // Lấy nguồn tài liệu của câu trả lời AI
    List<AIMessageSource>
    findByMessage_MessageIdOrderBySourceOrderAsc(
            Long messageId
    );

    // Lấy lịch sử sử dụng một Chunk
    List<AIMessageSource> findByChunk_ChunkId(
            Long chunkId
    );

    // Xóa nguồn liên quan đến một tin nhắn
    void deleteByMessage_MessageId(Long messageId);
}
