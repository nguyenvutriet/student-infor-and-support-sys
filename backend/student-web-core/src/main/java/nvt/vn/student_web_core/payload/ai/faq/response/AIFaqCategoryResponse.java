
package nvt.vn.student_web_core.payload.ai.faq.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AIFaqCategoryResponse {

    private Long categoryId;

    private String name;

    private String description;

    private Boolean isActive;

    private Integer displayOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Long faqCount;
}
