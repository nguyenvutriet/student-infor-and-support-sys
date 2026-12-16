
package nvt.vn.student_web_core.payload.ai;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AIFeedbackAdminDTO {

    private Long feedbackId;
    private Long messageId;

    private String userId;
    private String userName;

    private String rating;
    private String reason;
    private String comment;

    private String reviewStatus;

    private LocalDateTime createdAt;
    private String questionContent;
    private String messageContent;

    private String reviewerName;
    private LocalDateTime reviewedAt;
}
