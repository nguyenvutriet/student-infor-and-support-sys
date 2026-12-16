
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.payload.ai.AIConversationDTO;
import nvt.vn.student_web_core.payload.ai.AIMessageDTO;
import nvt.vn.student_web_core.payload.ai.AISourceDTO;
import nvt.vn.student_web_core.model.ai.AIMessageRole;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIConversation;
import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.model.ai.AIMessageSource;

import nvt.vn.student_web_core.repository.ai.AIConversationRepository;
import nvt.vn.student_web_core.repository.ai.AIMessageRepository;
import nvt.vn.student_web_core.repository.ai.AIMessageSourceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import nvt.vn.student_web_core.repository.ai.AIFeedbackRepository;
@Service
@RequiredArgsConstructor
public class AIConversationService {

    private final AIConversationRepository conversationRepository;
    private final AIMessageRepository messageRepository;
    private final AIMessageSourceRepository messageSourceRepository;
    private final AIFeedbackRepository feedbackRepository;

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

        // Kiểm tra quyền sở hữu cuộc hội thoại
        getConversation(conversationId, user);

        List<AIMessage> messages =
                messageRepository
                        .findByConversation_ConversationIdOrderByCreatedAtAsc(
                                conversationId
                        );

        return messages.stream()
                .map(message -> toMessageDTO(message, user))
                .toList();
    }

    // 5. Chuyển Entity Conversation thành DTO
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

    // 6. Chuyển Entity Message thành DTO, bao gồm nguồn tham khảo
    private AIMessageDTO toMessageDTO(
            AIMessage message,
            User user
    ) {

        AIMessageDTO dto = new AIMessageDTO();

        dto.setMessageId(message.getMessageId());
        dto.setSenderType(message.getSenderType().name());
        dto.setContent(message.getContent());
        dto.setModelName(message.getModelName());
        dto.setCreatedAt(message.getCreatedAt());

        // Lấy đánh giá của người dùng hiện tại
        if (message.getSenderType() == AIMessageRole.ASSISTANT) {

            var feedback = feedbackRepository
                    .findByMessage_MessageIdAndUser_UserId(
                            message.getMessageId(),
                            user.getUserId()
                    );

            dto.setFeedbackSubmitted(feedback.isPresent());

            dto.setFeedbackRating(
                    feedback.map(item -> item.getRating().name())
                            .orElse(null)
            );

        } else {
            dto.setFeedbackSubmitted(false);
            dto.setFeedbackRating(null);
        }

        // Lấy danh sách nguồn tham khảo
        List<AIMessageSource> messageSources =
                messageSourceRepository
                        .findByMessage_MessageIdOrderBySourceOrderAsc(
                                message.getMessageId()
                        );

        List<AISourceDTO> sources = messageSources.stream()
                .map(source -> {

                    AISourceDTO sourceDTO = new AISourceDTO();

                    var chunk = source.getChunk();
                    var document = chunk.getDocument();

                    sourceDTO.setDocumentId(document.getDocumentId());
                    sourceDTO.setDocumentTitle(document.getTitle());
                    sourceDTO.setCategory(document.getCategory());
                    sourceDTO.setPageNumber(chunk.getPageNumber());
                    sourceDTO.setRelevanceScore(source.getRelevanceScore());
                    sourceDTO.setSourceOrder(source.getSourceOrder());

                    return sourceDTO;
                })
                .toList();

        dto.setSources(sources);

        return dto;
    }

    // 7. Lấy DTO của một tin nhắn
    public AIMessageDTO getMessageDTO(
            AIMessage message,
            User user
    ) {
        return toMessageDTO(message, user);
    }

    // 8. Lấy DTO của một cuộc hội thoại
    public AIConversationDTO getConversationDTO(
            Long conversationId,
            User user
    ) {

        AIConversation conversation =
                getConversation(conversationId, user);

        return toConversationDTO(conversation);
    }
}
