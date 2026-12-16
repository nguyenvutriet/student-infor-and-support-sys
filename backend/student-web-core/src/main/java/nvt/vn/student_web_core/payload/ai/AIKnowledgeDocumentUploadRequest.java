
package nvt.vn.student_web_core.payload.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AIKnowledgeDocumentUploadRequest {

    @NotBlank(message = "Tiêu đề tài liệu không được để trống")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Danh mục không được để trống")
    @Size(max = 100)
    private String category;

    @Size(max = 1000)
    private String description;
}
