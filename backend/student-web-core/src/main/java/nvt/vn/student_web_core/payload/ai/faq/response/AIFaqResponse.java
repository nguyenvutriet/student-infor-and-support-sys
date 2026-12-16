
package nvt.vn.student_web_core.payload.ai.faq.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AIFaqResponse {

    private Long faqId;

    private String question;

    private String answer;

    private Long categoryId;

    private String categoryName;

    private Boolean isActive;

    private Integer displayOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
