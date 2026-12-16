package nvt.vn.student_web_core.payload.ai;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import nvt.vn.student_web_core.model.ai.AIFeedbackRating;
import nvt.vn.student_web_core.model.ai.AIFeedbackReason;

@Getter
@Setter
public class AIFeedbackRequest {

    @NotNull(message = "ID tin nhắn không được để trống")
    private Long messageId;

    @NotNull(message = "Vui lòng chọn đánh giá")
    private AIFeedbackRating rating;

    private AIFeedbackReason reason;

    @Size(max = 2000, message = "Nội dung góp ý không được vượt quá 2000 ký tự")
    private String comment;
}

