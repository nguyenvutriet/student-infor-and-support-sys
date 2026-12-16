
package nvt.vn.student_web_core.payload.ai.faq.request;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AIFaqCategoryRequest {

    @NotBlank(message = "Tên danh mục không được để trống")
    @Size(max = 100, message = "Tên danh mục không được vượt quá 100 ký tự")
    private String name;

    @Size(max = 500, message = "Mô tả không được vượt quá 500 ký tự")
    private String description;

    private Boolean isActive = true;

    @Min(value = 0, message = "Thứ tự hiển thị không hợp lệ")
    private Integer displayOrder = 0;
}
