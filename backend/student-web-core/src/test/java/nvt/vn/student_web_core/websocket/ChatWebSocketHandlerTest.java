package nvt.vn.student_web_core.websocket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.security.Principal;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatWebSocketHandlerTest {

    @Mock private ChatSessionRegistry registry;
    @InjectMocks private ChatWebSocketHandler handler;

    @Test
    void testAfterConnectionEstablished_whenPrincipalPresent_registersAndSendsConnected() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        Principal principal = mock(Principal.class);
        when(session.getPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn("student1");

        handler.afterConnectionEstablished(session);

        verify(registry).register("student1", session);
        verify(session).sendMessage(argThat(message ->
                "{\"type\":\"CONNECTED\"}".equals(((TextMessage) message).getPayload())));
    }

    @Test
    void testAfterConnectionEstablished_whenPrincipalMissing_closesPolicyViolation() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getPrincipal()).thenReturn(null);

        handler.afterConnectionEstablished(session);

        verify(session).close(argThat(status -> status.getCode() == CloseStatus.POLICY_VIOLATION.getCode()));
        verifyNoInteractions(registry);
    }

    @Test
    void testHandleTextMessage_whenPayloadContainsPing_sendsPong() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);

        handler.handleTextMessage(session, new TextMessage("{\"type\":\"PING\"}"));

        verify(session).sendMessage(argThat(message ->
                "{\"type\":\"PONG\"}".equals(((TextMessage) message).getPayload())));
    }

    @Test
    void testAfterConnectionClosed_whenPrincipalPresent_unregistersSession() {
        WebSocketSession session = mock(WebSocketSession.class);
        Principal principal = mock(Principal.class);
        when(session.getPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn("staff1");

        handler.afterConnectionClosed(session, CloseStatus.NORMAL);

        verify(registry).unregister("staff1", session);
    }

    @Test
    void testHandleTransportError_closesSessionWithServerError() throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);

        handler.handleTransportError(session, new RuntimeException("lost connection"));

        verify(session).close(argThat(status -> status.getCode() == CloseStatus.SERVER_ERROR.getCode()));
    }
}
