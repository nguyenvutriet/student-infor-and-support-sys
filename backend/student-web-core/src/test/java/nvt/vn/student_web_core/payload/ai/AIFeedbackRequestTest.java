package nvt.vn.student_web_core.payload.ai;

import nvt.vn.student_web_core.model.ai.AIFeedbackRating;
import nvt.vn.student_web_core.model.ai.AIFeedbackReason;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIFeedbackRequestTest {
    @Test void gettersAndSetters_work() {
        AIFeedbackRequest request = new AIFeedbackRequest();
        request.setMessageId(3L);
        request.setRating(AIFeedbackRating.values()[0]);
        request.setReason(AIFeedbackReason.values()[0]);
        request.setComment("Câu trả lời hữu ích");
        assertEquals(3L, request.getMessageId());
        assertEquals(AIFeedbackRating.values()[0], request.getRating());
        assertEquals(AIFeedbackReason.values()[0], request.getReason());
        assertEquals("Câu trả lời hữu ích", request.getComment());
    }

    @Test void optionalFieldsCanBeNull() {
        AIFeedbackRequest request = new AIFeedbackRequest();
        assertNull(request.getReason());
        assertNull(request.getComment());
    }
}
