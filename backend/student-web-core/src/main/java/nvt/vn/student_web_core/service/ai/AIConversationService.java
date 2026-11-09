package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.payload.ai.AIConversationDTO;
import nvt.vn.student_web_core.payload.ai.AIMessageDTO;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIConversation;
import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.repository.ai.AIConversationRepository;
import nvt.vn.student_web_core.repository.ai.AIMessageRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AIConversationService {

    private final AIConversationRepository conversationRepository;
    private final AIMessageRepository messageRepository;

    // 1. Tạo cuộc hội thoại mới
    @Transactional
    public AIConversation createConversation(User user, String title) {

        AIConversation conversation = new AIConversation();

        conversation.setUser(user);
        conversation.setTitle(
                title == null || title.isBlank()
                        ? "Cuộc trò chuyện mới"
                        : title.trim()
        );

        return conversationRepository.save(conversation);
    }

    // 2. Lấy danh sách hội thoại của người dùng
    @Transactional(readOnly = true)
    public List<AIConversationDTO> getConversations(User user) {

        List<AIConversation> conversations =
                conversationRepository
                        .findByUser_UserIdOrderByUpdatedAtDesc(
                                user.getUserId()
                        );

        return conversations.stream()
                .map(this::toConversationDTO)
                .toList();
    }

    // 3. Lấy thông tin một cuộc hội thoại
    @Transactional(readOnly = true)
    public AIConversation getConversation(
            Long conversationId,
            User user
    ) {

        return conversationRepository
                .findByConversationIdAndUser_UserId(
                        conversationId,
                        user.getUserId()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy cuộc hội thoại"
                        )
                );
    }

    // 4. Lấy danh sách tin nhắn trong cuộc hội thoại
    @Transactional(readOnly = true)
    public List<AIMessageDTO> getMessages(
            Long conversationId,
            User user
    ) {

        // Kiểm tra quyền sở hữu trước khi lấy tin nhắn
        getConversation(conversationId, user);

        List<AIMessage> messages =
                messageRepository
                        .findByConversation_ConversationIdOrderByCreatedAtAsc(
                                conversationId
                        );

        return messages.stream()
                .map(this::toMessageDTO)
                .toList();
    }

    // Chuyển Entity Conversation thành DTO
    private AIConversationDTO toConversationDTO(
            AIConversation conversation
    ) {

        AIConversationDTO dto = new AIConversationDTO();

        dto.setConversationId(conversation.getConversationId());
        dto.setTitle(conversation.getTitle());
        dto.setCreatedAt(conversation.getCreatedAt());
        dto.setUpdatedAt(conversation.getUpdatedAt());

        dto.setMessageCount(
                messageRepository.countByConversation_ConversationId(
                        conversation.getConversationId()
                )
        );

        List<AIMessage> messages =
                messageRepository
                        .findByConversation_ConversationIdOrderByCreatedAtAsc(
                                conversation.getConversationId()
                        );

        if (!messages.isEmpty()) {
            AIMessage lastMessage = messages.get(messages.size() - 1);
            dto.setLastMessage(lastMessage.getContent());
        }

        return dto;
    }

    // Chuyển Entity Message thành DTO
    private AIMessageDTO toMessageDTO(AIMessage message) {

        AIMessageDTO dto = new AIMessageDTO();

        dto.setMessageId(message.getMessageId());
        dto.setSenderType(message.getSenderType().name());
        dto.setContent(message.getContent());
        dto.setModelName(message.getModelName());
        dto.setCreatedAt(message.getCreatedAt());

        return dto;
    }
}

