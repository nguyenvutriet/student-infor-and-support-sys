package nvt.vn.student_web_core.payload.ai;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIChatRequestTest {
    @Test void gettersAndSetters_work() {
        AIChatRequest request = new AIChatRequest();
        request.setConversationId(10L);
        request.setMessage("Xin chào");
        assertEquals(10L, request.getConversationId());
        assertEquals("Xin chào", request.getMessage());
    }

    @Test void conversationId_defaultsToNull() {
        assertNull(new AIChatRequest().getConversationId());
    }
}
