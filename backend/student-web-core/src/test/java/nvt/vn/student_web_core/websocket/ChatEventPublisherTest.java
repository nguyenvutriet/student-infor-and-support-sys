package nvt.vn.student_web_core.websocket;

import nvt.vn.student_web_core.payload.chat.ChatDto.ChatEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatEventPublisherTest {

    @Mock private ChatSessionRegistry registry;
    @Mock private JsonMapper mapper;
    @InjectMocks private ChatEventPublisher publisher;

    @Test
    void testPublish_whenNotInTransaction_serializesAndSendsToEveryRecipient() throws Exception {
        ChatEvent event = new ChatEvent("MESSAGE_CREATED", 10, "payload");
        when(mapper.writeValueAsString(event)).thenReturn("{\"type\":\"MESSAGE_CREATED\"}");

        publisher.publish(List.of("student1", "staff1"), event);

        verify(mapper).writeValueAsString(event);
        verify(registry).sendTo("student1", "{\"type\":\"MESSAGE_CREATED\"}");
        verify(registry).sendTo("staff1", "{\"type\":\"MESSAGE_CREATED\"}");
    }
}
