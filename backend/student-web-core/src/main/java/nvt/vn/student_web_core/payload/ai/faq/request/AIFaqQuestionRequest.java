package nvt.vn.student_web_core.payload.ai.faq.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AIFaqQuestionRequest {

    @NotBlank(message = "Câu hỏi không được để trống")
    @Size(max = 500, message = "Câu hỏi không được vượt quá 500 ký tự")
    private String question;
}