
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.ai.AIMessageRole;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIConversation;
import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.repository.ai.AIMessageRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AIChatService {

    private final AIConversationService conversationService;
    private final AIMessageRepository messageRepository;

    // 1. Lưu câu hỏi của sinh viên
    @Transactional
    public AIMessage saveUserMessage(
            Long conversationId,
            User user,
            String content
    ) {

        AIConversation conversation =
                conversationService.getConversation(
                        conversationId,
                        user
                );

        AIMessage message = new AIMessage();

        message.setConversation(conversation);
        message.setSenderType(AIMessageRole.USER);
        message.setContent(content.trim());

        return messageRepository.save(message);
    }

    // 2. Lưu câu trả lời của AI
    @Transactional
    public AIMessage saveAssistantMessage(
            Long conversationId,
            User user,
            String content,
            String modelName,
            Integer tokenUsage
    ) {

        AIConversation conversation =
                conversationService.getConversation(
                        conversationId,
                        user
                );

        AIMessage message = new AIMessage();

        message.setConversation(conversation);
        message.setSenderType(AIMessageRole.ASSISTANT);
        message.setContent(content);
        message.setModelName(modelName);
        message.setTokenUsage(tokenUsage);

        return messageRepository.save(message);
    }
}
