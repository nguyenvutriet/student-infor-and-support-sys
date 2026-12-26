package nvt.vn.student_web_core.payload.chat;

import nvt.vn.student_web_core.model.ai.AIReviewStatus;
import nvt.vn.student_web_core.payload.ai.AIFeedbackReviewRequest;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIFeedbackReviewRequestTest {
    @Test void reviewStatusCanBeSet() {
        AIFeedbackReviewRequest request = new AIFeedbackReviewRequest();
        AIReviewStatus status = AIReviewStatus.values()[0];
        request.setReviewStatus(status);
        assertEquals(status, request.getReviewStatus());
    }

    @Test void reviewStatusInitiallyNull() {
        assertNull(new AIFeedbackReviewRequest().getReviewStatus());
    }
}
