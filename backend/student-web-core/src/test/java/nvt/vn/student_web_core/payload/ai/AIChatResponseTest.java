package nvt.vn.student_web_core.payload.ai;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIChatResponseTest {
    @Test void gettersAndSetters_work() {
        AIChatResponse dto = new AIChatResponse();
        AIMessageDTO user = new AIMessageDTO();
        AIMessageDTO assistant = new AIMessageDTO();
        dto.setConversationId(15L);
        dto.setUserMessage(user);
        dto.setAssistantMessage(assistant);
        assertEquals(15L, dto.getConversationId());
        assertSame(user, dto.getUserMessage());
        assertSame(assistant, dto.getAssistantMessage());
    }
}
