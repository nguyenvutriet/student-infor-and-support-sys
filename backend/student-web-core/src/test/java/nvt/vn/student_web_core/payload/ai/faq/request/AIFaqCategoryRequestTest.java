package nvt.vn.student_web_core.payload.ai.faq.request;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIFaqCategoryRequestTest {
    @Test void defaultValues_areInitialized() {
        AIFaqCategoryRequest request = new AIFaqCategoryRequest();
        assertEquals(Boolean.TRUE, request.getIsActive());
        assertEquals(0, request.getDisplayOrder());
    }

    @Test void gettersAndSetters_work() {
        AIFaqCategoryRequest request = new AIFaqCategoryRequest();
        request.setName("Học vụ");
        request.setDescription("Thông tin học vụ");
        request.setIsActive(false);
        request.setDisplayOrder(3);
        assertEquals("Học vụ", request.getName());
        assertEquals("Thông tin học vụ", request.getDescription());
        assertFalse(request.getIsActive());
        assertEquals(3, request.getDisplayOrder());
    }
}
