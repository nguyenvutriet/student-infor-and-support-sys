package nvt.vn.student_web_core.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import static org.mockito.Mockito.*;

class ChatSessionRegistryTest {

    @Test
    void testSendTo_whenSessionIsOpen_sendsTextMessageToUser() throws Exception {
        ChatSessionRegistry registry = new ChatSessionRegistry();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("session-1");
        when(session.isOpen()).thenReturn(true);
        registry.register("student1", session);

        registry.sendTo("student1", "{\"type\":\"CONNECTED\"}");

        verify(session).sendMessage(argThat(message ->
                "{\"type\":\"CONNECTED\"}".equals(((TextMessage) message).getPayload())));
    }

    @Test
    void testSendTo_whenUserHasNoSession_skipsSend() {
        ChatSessionRegistry registry = new ChatSessionRegistry();
        WebSocketSession session = mock(WebSocketSession.class);

        registry.sendTo("missing", "payload");

        verifyNoInteractions(session);
    }

    @Test
    void testUnregister_whenSessionIdMatches_removesSession() throws Exception {
        ChatSessionRegistry registry = new ChatSessionRegistry();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("session-1");
        registry.register("student1", session);

        registry.unregister("student1", session);
        registry.sendTo("student1", "payload");

        verify(session, never()).sendMessage(any(TextMessage.class));
    }

    @Test
    void testSend_whenCalled_delegatesToSendToUser() throws Exception {
        ChatSessionRegistry registry = new ChatSessionRegistry();
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("session-1");
        when(session.isOpen()).thenReturn(true);
        registry.register("staff1", session);

        registry.send(session, "staff1", "payload");

        verify(session).sendMessage(any(TextMessage.class));
    }
}
