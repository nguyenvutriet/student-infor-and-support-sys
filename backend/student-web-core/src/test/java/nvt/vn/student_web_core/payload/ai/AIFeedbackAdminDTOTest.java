package nvt.vn.student_web_core.payload.ai;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class AIFeedbackAdminDTOTest {
    @Test void builderPopulatesFields() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 10, 0);
        AIFeedbackAdminDTO dto = AIFeedbackAdminDTO.builder()
                .feedbackId(1L).messageId(2L).userId("sv01").userName("Sinh viên")
                .rating("GOOD").reason("ACCURACY").comment("Rõ ràng")
                .reviewStatus("REVIEWED").createdAt(now).questionContent("Học phí?")
                .messageContent("Xem cổng sinh viên").reviewerName("Admin").reviewedAt(now)
                .build();
        assertEquals(1L, dto.getFeedbackId());
        assertEquals(2L, dto.getMessageId());
        assertEquals("sv01", dto.getUserId());
        assertEquals("Sinh viên", dto.getUserName());
        assertEquals("GOOD", dto.getRating());
        assertEquals("ACCURACY", dto.getReason());
        assertEquals("Rõ ràng", dto.getComment());
        assertEquals("REVIEWED", dto.getReviewStatus());
        assertEquals(now, dto.getCreatedAt());
        assertEquals("Học phí?", dto.getQuestionContent());
        assertEquals("Xem cổng sinh viên", dto.getMessageContent());
        assertEquals("Admin", dto.getReviewerName());
        assertEquals(now, dto.getReviewedAt());
    }
}
