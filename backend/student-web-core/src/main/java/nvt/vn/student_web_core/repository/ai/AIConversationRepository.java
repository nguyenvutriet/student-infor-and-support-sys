
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AIConversationRepository
        extends JpaRepository<AIConversation, Long> {

    // Lấy tất cả hội thoại của một người dùng
    List<AIConversation> findByUser_UserIdOrderByUpdatedAtDesc(
            String userId
    );

    // Tìm hội thoại theo ID và người sở hữu
    Optional<AIConversation> findByConversationIdAndUser_UserId(
            Long conversationId,
            String userId
    );

    // Đếm số hội thoại của người dùng
    long countByUser_UserId(String userId);
}
