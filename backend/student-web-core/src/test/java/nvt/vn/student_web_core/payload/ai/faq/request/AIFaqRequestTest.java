package nvt.vn.student_web_core.payload.ai.faq.request;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIFaqRequestTest {
    @Test void defaultValues_areInitialized() {
        AIFaqRequest request = new AIFaqRequest();
        assertEquals(Boolean.TRUE, request.getIsActive());
        assertEquals(0, request.getDisplayOrder());
    }

    @Test void gettersAndSetters_work() {
        AIFaqRequest request = new AIFaqRequest();
        request.setQuestion("Hỏi về học phí");
        request.setAnswer("Liên hệ phòng đào tạo");
        request.setCategoryId(2L);
        request.setIsActive(false);
        request.setDisplayOrder(5);
        assertEquals("Hỏi về học phí", request.getQuestion());
        assertEquals("Liên hệ phòng đào tạo", request.getAnswer());
        assertEquals(2L, request.getCategoryId());
        assertFalse(request.getIsActive());
        assertEquals(5, request.getDisplayOrder());
    }
}
