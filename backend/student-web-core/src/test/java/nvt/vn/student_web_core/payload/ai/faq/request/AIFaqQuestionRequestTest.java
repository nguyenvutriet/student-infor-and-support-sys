package nvt.vn.student_web_core.payload.ai.faq.request;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIFaqQuestionRequestTest {
    @Test void gettersAndSetters_work() {
        AIFaqQuestionRequest request = new AIFaqQuestionRequest();
        request.setQuestion("Học phí đóng khi nào?");
        assertEquals("Học phí đóng khi nào?", request.getQuestion());
    }

    @Test void questionInitiallyNull() {
        assertNull(new AIFaqQuestionRequest().getQuestion());
    }
}
