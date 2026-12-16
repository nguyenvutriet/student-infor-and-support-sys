package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.*;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.repository.ai.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AIChatServiceTest {
 @Mock AIConversationService conversations; @Mock AIMessageRepository messages;
 @Mock AIKnowledgeRetrievalService retrieval; @Mock AIAnswerGenerationService generation;
 @Mock AIKnowledgeChunkRepository chunks; @Mock AIMessageSourceRepository sources;
 @Mock AIFaqService faq; @Mock User user; @InjectMocks AIChatService service;
 @Test void rejectsNullQuestion(){assertThrows(IllegalArgumentException.class,()->service.chat(1L,user,null));verifyNoInteractions(faq,retrieval,generation);}
 @Test void rejectsBlankQuestion(){assertThrows(IllegalArgumentException.class,()->service.chat(1L,user,"  "));verifyNoInteractions(faq,retrieval,generation);}
 @Test void answersFromFaq(){AIConversation c=new AIConversation();when(conversations.getConversation(1L,user)).thenReturn(c);when(messages.save(any())).thenAnswer(i->i.getArgument(0));AIFaqResponse f=mock(AIFaqResponse.class);when(faq.findMatchingFaq("Học phí?")).thenReturn(Optional.of(f));when(f.getAnswer()).thenReturn("Tra cứu trên cổng sinh viên");AIMessage result=service.chat(1L,user," Học phí? ");assertEquals("Tra cứu trên cổng sinh viên",result.getContent());assertEquals("FAQ",result.getModelName());verifyNoInteractions(retrieval,generation);}

package nvt.vn.student_web_core.service.ai;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIChatServiceTest {

    @Mock
    private AIConversationService conversationService;

    @Mock
    private AIMessageRepository messageRepository;

    @Mock
    private AIKnowledgeRetrievalService retrievalService;

    @Mock
    private AIAnswerGenerationService answerGenerationService;

    @Mock
    private AIKnowledgeChunkRepository chunkRepository;

    @Mock
    private AIMessageSourceRepository messageSourceRepository;

    @Mock
    private AIFaqService faqService;

    @Mock
    private User user;

    @InjectMocks
    private AIChatService aiChatService;

    private AIConversation conversation;

    @BeforeEach
    void setUp() {
        conversation = new AIConversation();
        conversation.setConversationId(1L);
    }

    // ==========================================
    // 1. SAVE USER MESSAGE
    // ==========================================

    @Test
    void saveUserMessage_shouldSaveTrimmedContent() {

        when(conversationService.getConversation(1L, user))
                .thenReturn(conversation);

        when(messageRepository.save(any(AIMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AIMessage result = aiChatService.saveUserMessage(
                1L,
                user,
                "  Xin chào  "
        );

        assertNotNull(result);
        assertEquals("Xin chào", result.getContent());
        assertEquals(AIMessageRole.USER, result.getSenderType());
        assertSame(conversation, result.getConversation());

        verify(conversationService).getConversation(1L, user);
        verify(messageRepository).save(any(AIMessage.class));
    }

    // ==========================================
    // 2. SAVE ASSISTANT MESSAGE
    // ==========================================

    @Test
    void saveAssistantMessage_shouldSaveAssistantContent() {

        when(conversationService.getConversation(1L, user))
                .thenReturn(conversation);

        when(messageRepository.save(any(AIMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AIMessage result = aiChatService.saveAssistantMessage(
                1L,
                user,
                "Câu trả lời từ AI",
                "gpt-4.1-mini",
                100
        );

        assertNotNull(result);
        assertEquals("Câu trả lời từ AI", result.getContent());
        assertEquals(AIMessageRole.ASSISTANT, result.getSenderType());
        assertEquals("gpt-4.1-mini", result.getModelName());
        assertEquals(100, result.getTokenUsage());
        assertSame(conversation, result.getConversation());

        verify(messageRepository).save(any(AIMessage.class));
    }

    // ==========================================
    // 3. CHAT VALIDATION
    // ==========================================

    @Test
    void chat_shouldThrowException_whenQuestionIsNull() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> aiChatService.chat(1L, user, null)
        );

        assertEquals(
                "Câu hỏi không được để trống",
                exception.getMessage()
        );

        verifyNoInteractions(
                conversationService,
                messageRepository,
                faqService,
                retrievalService,
                answerGenerationService
        );
    }

    @Test
    void chat_shouldThrowException_whenQuestionIsBlank() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> aiChatService.chat(1L, user, "   ")
        );

        assertEquals(
                "Câu hỏi không được để trống",
                exception.getMessage()
        );

        verifyNoInteractions(
                conversationService,
                messageRepository,
                faqService,
                retrievalService,
                answerGenerationService
        );
    }

    // ==========================================
    // 4. CHAT USING FAQ
    // ==========================================

    @Test
    void chat_shouldReturnFaqAnswer_whenFaqMatched() {

        AIFaqResponse faq = mock(AIFaqResponse.class);

        when(conversationService.getConversation(1L, user))
                .thenReturn(conversation);

        when(messageRepository.save(any(AIMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(faqService.findMatchingFaq("Học phí là bao nhiêu?"))
                .thenReturn(Optional.of(faq));

        when(faq.getAnswer())
                .thenReturn("Thông tin học phí");

        AIMessage result = aiChatService.chat(
                1L,
                user,
                "  Học phí là bao nhiêu?  "
        );

        assertNotNull(result);
        assertEquals("Thông tin học phí", result.getContent());
        assertEquals(AIMessageRole.ASSISTANT, result.getSenderType());
        assertEquals("FAQ", result.getModelName());

        verify(faqService).findMatchingFaq("Học phí là bao nhiêu?");

        verify(retrievalService, never())
                .retrieve(anyString(), anyInt());

        verifyNoInteractions(answerGenerationService);
    }

    // ==========================================
    // 5. CHAT USING RAG
    // ==========================================

    @Test
    void chat_shouldUseRag_whenFaqNotMatched() {

        List<AIKnowledgeRetrievalService.RetrievedChunk> sources =
                List.of(
                        new AIKnowledgeRetrievalService.RetrievedChunk(
                                10L,
                                20L,
                                "Nội dung tài liệu",
                                2,
                                0.95f,
                                1
                        )
                );

        when(conversationService.getConversation(1L, user))
                .thenReturn(conversation);

        when(messageRepository.save(any(AIMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(faqService.findMatchingFaq("Quy chế đào tạo"))
                .thenReturn(Optional.empty());

        when(retrievalService.retrieve("Quy chế đào tạo", 5))
                .thenReturn(sources);

        when(answerGenerationService.generateAnswer(
                "Quy chế đào tạo",
                sources
        )).thenReturn("Đây là câu trả lời RAG");

        AIMessage result = aiChatService.chat(
                1L,
                user,
                " Quy chế đào tạo "
        );

        assertNotNull(result);
        assertEquals("Đây là câu trả lời RAG", result.getContent());
        assertEquals(AIMessageRole.ASSISTANT, result.getSenderType());
        assertEquals("gpt-4.1-mini", result.getModelName());

        verify(faqService).findMatchingFaq("Quy chế đào tạo");

        verify(retrievalService)
                .retrieve("Quy chế đào tạo", 5);

        verify(answerGenerationService)
                .generateAnswer("Quy chế đào tạo", sources);
    }

    // ==========================================
    // 6. SAVE MESSAGE SOURCES
    // ==========================================

    @Test
    void saveMessageSources_shouldDoNothing_whenSourcesAreNull() {

        AIMessage message = new AIMessage();

        aiChatService.saveMessageSources(message, null);

        verifyNoInteractions(
                chunkRepository,
                messageSourceRepository
        );
    }

    @Test
    void saveMessageSources_shouldDoNothing_whenSourcesAreEmpty() {

        AIMessage message = new AIMessage();

        aiChatService.saveMessageSources(message, List.of());

        verifyNoInteractions(
                chunkRepository,
                messageSourceRepository
        );
    }

    @Test
    void saveMessageSources_shouldSaveExistingChunks() {

        AIMessage message = new AIMessage();

        AIKnowledgeChunk chunk = new AIKnowledgeChunk();
        chunk.setChunkId(10L);

        List<AIKnowledgeRetrievalService.RetrievedChunk> sources =
                List.of(
                        new AIKnowledgeRetrievalService.RetrievedChunk(
                                10L,
                                20L,
                                "Nội dung tài liệu",
                                2,
                                0.95f,
                                1
                        )
                );

        when(chunkRepository.findAllById(List.of(10L)))
                .thenReturn(List.of(chunk));

        aiChatService.saveMessageSources(message, sources);

        verify(chunkRepository)
                .findAllById(List.of(10L));

        ArgumentCaptor<Iterable<AIMessageSource>> captor =
                ArgumentCaptor.forClass(Iterable.class);

        verify(messageSourceRepository)
                .saveAll(captor.capture());

        List<AIMessageSource> savedSources = new ArrayList<>();

        captor.getValue().forEach(savedSources::add);

        assertEquals(1, savedSources.size());

        AIMessageSource savedSource = savedSources.get(0);

        assertSame(message, savedSource.getMessage());
        assertSame(chunk, savedSource.getChunk());
        assertEquals(
                0.95,
                savedSource.getRelevanceScore(),
                0.000001
        );
        assertEquals(1, savedSource.getSourceOrder());
    }

    @Test
    void saveMessageSources_shouldSkipMissingChunks() {

        AIMessage message = new AIMessage();

        List<AIKnowledgeRetrievalService.RetrievedChunk> sources =
                List.of(
                        new AIKnowledgeRetrievalService.RetrievedChunk(
                                999L,
                                20L,
                                "Nội dung không tồn tại",
                                2,
                                0.95f,
                                1
                        )
                );

        when(chunkRepository.findAllById(List.of(999L)))
                .thenReturn(List.of());

        aiChatService.saveMessageSources(message, sources);

        verify(chunkRepository)
                .findAllById(List.of(999L));

        verify(messageSourceRepository, never())
                .saveAll(anyList());
    }

    // ==========================================
    // 7. SAVE ASSISTANT RESPONSE
    // ==========================================

    @Test
    void saveAssistantResponse_shouldSaveMessageAndSources() {

        AIMessage savedMessage = new AIMessage();

        when(conversationService.getConversation(1L, user))
                .thenReturn(conversation);

        when(messageRepository.save(any(AIMessage.class)))
                .thenReturn(savedMessage);

        AIMessage result = aiChatService.saveAssistantResponse(
                1L,
                user,
                "Câu trả lời từ AI",
                "gpt-4.1-mini",
                null,
                List.of()
        );

        assertNotNull(result);
        assertSame(savedMessage, result);

        verify(messageRepository)
                .save(any(AIMessage.class));

        verifyNoInteractions(
                chunkRepository,
                messageSourceRepository
        );
    }
}
