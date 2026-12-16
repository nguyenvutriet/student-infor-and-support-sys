package nvt.vn.student_web_core.payload.ai;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import nvt.vn.student_web_core.model.ai.AIReviewStatus;

@Getter
@Setter
public class AIFeedbackReviewRequest {

    @NotNull(message = "Vui lòng chọn trạng thái xử lý.")
    private AIReviewStatus reviewStatus;
}