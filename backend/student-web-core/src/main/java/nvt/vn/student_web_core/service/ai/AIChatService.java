
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIConversation;
import nvt.vn.student_web_core.model.ai.AIKnowledgeChunk;
import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.model.ai.AIMessageRole;
import nvt.vn.student_web_core.model.ai.AIMessageSource;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.repository.ai.AIMessageRepository;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeChunkRepository;
import nvt.vn.student_web_core.repository.ai.AIMessageSourceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AIChatService {

    private final AIConversationService conversationService;
    private final AIMessageRepository messageRepository;

    private final AIKnowledgeRetrievalService retrievalService;
    private final AIAnswerGenerationService answerGenerationService;

    private final AIKnowledgeChunkRepository chunkRepository;
    private final AIMessageSourceRepository messageSourceRepository;

    private final AIFaqService faqService;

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

    // 3. Xử lý câu hỏi bằng RAG
    // 3. Xử lý câu hỏi bằng FAQ trước, nếu không có thì chạy RAG
    public AIMessage chat(
            Long conversationId,
            User user,
            String question
    ) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Câu hỏi không được để trống"
            );
        }

        question = question.trim();

        // Bước 1: Lưu câu hỏi sinh viên
        saveUserMessage(
                conversationId,
                user,
                question
        );

        // Bước 2: Kiểm tra FAQ chính và câu hỏi tương đương
        AIFaqResponse matchedFaq = faqService
                .findMatchingFaq(question)
                .orElse(null);

        // Bước 3: Nếu tìm thấy FAQ, trả lời trực tiếp
        if (matchedFaq != null) {

            return saveAssistantResponse(
                    conversationId,
                    user,
                    matchedFaq.getAnswer(),
                    "FAQ",
                    null,
                    List.of()
            );
        }

        // Bước 4: Không tìm thấy FAQ, chạy RAG
        List<AIKnowledgeRetrievalService.RetrievedChunk> sources =
                retrievalService.retrieve(question, 5);

        // Bước 5: Sinh câu trả lời bằng GPT
        String answer = answerGenerationService.generateAnswer(
                question,
                sources
        );

        // Bước 6: Lưu câu trả lời và nguồn tham khảo
        return saveAssistantResponse(
                conversationId,
                user,
                answer,
                "gpt-4.1-mini",
                null,
                sources
        );
    }

    // 4. Lưu các nguồn tài liệu được sử dụng
    public void saveMessageSources(
            AIMessage message,
            List<AIKnowledgeRetrievalService.RetrievedChunk> sources
    ) {
        if (sources == null || sources.isEmpty()) {
            return;
        }

        // Lấy toàn bộ chunkId
        List<Long> chunkIds = sources.stream()
                .map(AIKnowledgeRetrievalService.RetrievedChunk::chunkId)
                .distinct()
                .toList();

        // Truy vấn tất cả chunk trong một lần
        Iterable<AIKnowledgeChunk> chunks =
                chunkRepository.findAllById(chunkIds);

        // Tạo Map để tra cứu nhanh
        Map<Long, AIKnowledgeChunk> chunkMap = new HashMap<>();

        for (AIKnowledgeChunk chunk : chunks) {
            chunkMap.put(chunk.getChunkId(), chunk);
        }

        List<AIMessageSource> messageSources = new ArrayList<>();

        for (var source : sources) {

            AIKnowledgeChunk chunk = chunkMap.get(source.chunkId());

            if (chunk == null) {
                continue;
            }

            AIMessageSource messageSource = new AIMessageSource();

            messageSource.setMessage(message);
            messageSource.setChunk(chunk);

            messageSource.setRelevanceScore(
                    (double) source.relevanceScore()
            );

            messageSource.setSourceOrder(
                    source.sourceOrder()
            );

            messageSources.add(messageSource);
        }

        if (!messageSources.isEmpty()) {
            messageSourceRepository.saveAll(messageSources);
        }
    }

    // Lưu câu trả lời AI và các nguồn tham khảo trong cùng transaction
    @Transactional
    public AIMessage saveAssistantResponse(
            Long conversationId,
            User user,
            String content,
            String modelName,
            Integer tokenUsage,
            List<AIKnowledgeRetrievalService.RetrievedChunk> sources
    ) {

        // 1. Lấy cuộc hội thoại
        AIConversation conversation =
                conversationService.getConversation(
                        conversationId,
                        user
                );

        // 2. Tạo tin nhắn AI
        AIMessage message = new AIMessage();

        message.setConversation(conversation);
        message.setSenderType(AIMessageRole.ASSISTANT);
        message.setContent(content);
        message.setModelName(modelName);
        message.setTokenUsage(tokenUsage);

        // 3. Lưu tin nhắn AI
        AIMessage savedMessage = messageRepository.save(message);

        // 4. Lưu nguồn tham khảo
        saveMessageSources(savedMessage, sources);

        // 5. Trả về tin nhắn đã lưu
        return savedMessage;
    }
}
