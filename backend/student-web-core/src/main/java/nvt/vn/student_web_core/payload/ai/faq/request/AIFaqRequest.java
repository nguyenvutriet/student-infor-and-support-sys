
package nvt.vn.student_web_core.payload.ai.faq.request;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AIFaqRequest {

    @NotBlank(message = "Câu hỏi không được để trống")
    @Size(max = 500, message = "Câu hỏi không được vượt quá 500 ký tự")
    private String question;

    @NotBlank(message = "Câu trả lời không được để trống")
    private String answer;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    private Boolean isActive = true;

    @Min(value = 0, message = "Thứ tự hiển thị không hợp lệ")
    private Integer displayOrder = 0;
}
