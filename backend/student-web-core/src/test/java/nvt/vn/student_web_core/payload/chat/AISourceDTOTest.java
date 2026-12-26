package nvt.vn.student_web_core.payload.chat;

import nvt.vn.student_web_core.payload.ai.AISourceDTO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AISourceDTOTest {
    @Test void gettersAndSetters_work() {
        AISourceDTO dto = new AISourceDTO();
        dto.setDocumentId(1L);
        dto.setDocumentTitle("Quy chế đào tạo");
        dto.setCategory("Quy chế");
        dto.setPageNumber(5);
        dto.setRelevanceScore(0.92);
        dto.setSourceOrder(1);
        assertEquals(1L, dto.getDocumentId());
        assertEquals("Quy chế đào tạo", dto.getDocumentTitle());
        assertEquals("Quy chế", dto.getCategory());
        assertEquals(5, dto.getPageNumber());
        assertEquals(0.92, dto.getRelevanceScore());
        assertEquals(1, dto.getSourceOrder());
    }
}
