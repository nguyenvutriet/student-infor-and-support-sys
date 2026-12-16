
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.model.ai.AIMessageRole;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AIMessageRepository
        extends JpaRepository<AIMessage, Long> {

    // Lấy tin nhắn theo cuộc hội thoại
    List<AIMessage> findByConversation_ConversationIdOrderByCreatedAtAsc(
            Long conversationId
    );

    // Lấy tin nhắn theo ID và người sở hữu hội thoại
    Optional<AIMessage> findByMessageIdAndConversation_User_UserId(
            Long messageId,
            String userId
    );

    // Đếm số tin nhắn trong hội thoại
    long countByConversation_ConversationId(
            Long conversationId
    );

    // Lấy tin nhắn theo vai trò người gửi
    Optional<AIMessage>
    findFirstByConversation_ConversationIdAndSenderTypeAndMessageIdLessThanOrderByMessageIdDesc(
            Long conversationId,
            AIMessageRole senderType,
            Long messageId
    );
}
