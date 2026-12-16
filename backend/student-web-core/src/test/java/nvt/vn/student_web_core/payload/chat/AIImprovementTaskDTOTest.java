package nvt.vn.student_web_core.payload.chat;

import nvt.vn.student_web_core.payload.ai.AIImprovementTaskDTO;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class AIImprovementTaskDTOTest {
    @Test void gettersAndSetters_work() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 9, 0);
        AIImprovementTaskDTO dto = new AIImprovementTaskDTO();
        dto.setTaskId(1L);
        dto.setFeedbackId(2L);
        dto.setMessageId(3L);
        dto.setIssueType("INACCURATE");
        dto.setProposedSolution("Bổ sung tài liệu");
        dto.setStatus("IN_PROGRESS");
        dto.setAssignedToId("admin");
        dto.setAssignedToName("Quản trị viên");
        dto.setResolutionNote("Đã cập nhật");
        dto.setCreatedAt(now);
        dto.setCompletedAt(now);
        assertEquals(1L, dto.getTaskId());
        assertEquals(2L, dto.getFeedbackId());
        assertEquals(3L, dto.getMessageId());
        assertEquals("INACCURATE", dto.getIssueType());
        assertEquals("Bổ sung tài liệu", dto.getProposedSolution());
        assertEquals("IN_PROGRESS", dto.getStatus());
        assertEquals("admin", dto.getAssignedToId());
        assertEquals("Quản trị viên", dto.getAssignedToName());
        assertEquals("Đã cập nhật", dto.getResolutionNote());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(now, dto.getCompletedAt());
    }
}
