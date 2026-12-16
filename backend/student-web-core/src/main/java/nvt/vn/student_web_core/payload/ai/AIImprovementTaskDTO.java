package nvt.vn.student_web_core.payload.ai;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AIImprovementTaskDTO {

    private Long taskId;

    private Long feedbackId;

    private Long messageId;

    private String issueType;

    private String proposedSolution;

    private String status;

    private String assignedToId;

    private String assignedToName;

    private String resolutionNote;

    private LocalDateTime createdAt;

    private LocalDateTime completedAt;
}
