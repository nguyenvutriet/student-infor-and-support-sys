
package nvt.vn.student_web_core.payload.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AIChatRequest {

    // ID cuộc hội thoại, null nếu bắt đầu cuộc trò chuyện mới
    private Long conversationId;

    // Nội dung câu hỏi
    @NotBlank(message = "Nội dung câu hỏi không được để trống")
    @Size(max = 5000, message = "Câu hỏi không được vượt quá 5000 ký tự")
    private String message;
}
