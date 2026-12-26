package nvt.vn.student_web_core.controller.ai;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIConversation;
import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.payload.ai.*;
import nvt.vn.student_web_core.service.ai.*;
import nvt.vn.student_web_core.util.AuthUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIChatControllerTest {
    @Mock AIChatService chatService;
    @Mock AIConversationService conversationService;
    @Mock AuthUtil authUtil;
    @Mock AIFeedbackService feedbackService;
    @InjectMocks AIChatController controller;

    @Test void chat_createsConversationWhenIdIsNull() {
        User user = mock(User.class);
        AIConversation conversation = mock(AIConversation.class);
        AIMessage message = mock(AIMessage.class);
        AIMessageDTO messageDTO = new AIMessageDTO();
        when(authUtil.loggedInUser()).thenReturn(user);
        when(conversationService.createConversation(eq(user), anyString())).thenReturn(conversation);
        when(conversation.getConversationId()).thenReturn(11L);
        when(chatService.chat(11L, user, "Xin chao")).thenReturn(message);
        when(conversationService.getMessageDTO(message, user)).thenReturn(messageDTO);

        AIChatRequest request = new AIChatRequest();
        request.setMessage("  Xin chao  ");
        var response = controller.chat(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(11L, response.getBody().getConversationId());
        assertSame(messageDTO, response.getBody().getAssistantMessage());
        verify(conversationService).createConversation(eq(user), eq("Xin chao"));
    }

    @Test void chat_reusesExistingConversation() {
        User user = mock(User.class);
        AIMessage message = mock(AIMessage.class);
        AIMessageDTO dto = new AIMessageDTO();
        when(authUtil.loggedInUser()).thenReturn(user);
        when(chatService.chat(5L, user, "Hello")).thenReturn(message);
        when(conversationService.getMessageDTO(message, user)).thenReturn(dto);

        AIChatRequest request = new AIChatRequest();
        request.setConversationId(5L);
        request.setMessage("Hello");

        var response = controller.chat(request);
        assertEquals(5L, response.getBody().getConversationId());
        verify(conversationService, never()).createConversation(any(), anyString());
    }

    @Test void getConversations_returnsCurrentUsersConversations() {
        User user = mock(User.class);
        List<AIConversationDTO> expected = List.of(new AIConversationDTO());
        when(authUtil.loggedInUser()).thenReturn(user);
        when(conversationService.getConversations(user)).thenReturn(expected);

        var response = controller.getConversations();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expected, response.getBody());
    }

    @Test void getMessages_passesConversationIdAndUser() {
        User user = mock(User.class);
        List<AIMessageDTO> expected = List.of(new AIMessageDTO());
        when(authUtil.loggedInUser()).thenReturn(user);
        when(conversationService.getMessages(9L, user)).thenReturn(expected);

        var response = controller.getMessages(9L);
        assertSame(expected, response.getBody());
    }

    @Test void createConversation_returnsCreated() {
        User user = mock(User.class);
        AIConversation conversation = mock(AIConversation.class);
        AIConversationDTO dto = new AIConversationDTO();
        when(authUtil.loggedInUser()).thenReturn(user);
        when(conversationService.createConversation(user, "Cuộc trò chuyện mới")).thenReturn(conversation);
        when(conversation.getConversationId()).thenReturn(12L);
        when(conversationService.getConversationDTO(12L, user)).thenReturn(dto);

        var response = controller.createConversation();
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(dto, response.getBody());
    }

    @Test void submitFeedback_delegatesToService() {
        User user = mock(User.class);
        AIFeedbackRequest request = new AIFeedbackRequest();
        when(authUtil.loggedInUser()).thenReturn(user);

        var response = controller.submitFeedback(request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(feedbackService).submitFeedback(request, user);
    }
}
