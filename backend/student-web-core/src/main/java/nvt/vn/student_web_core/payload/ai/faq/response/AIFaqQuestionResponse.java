package nvt.vn.student_web_core.payload.ai.faq.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AIFaqQuestionResponse {

    private Long questionId;
    private Long faqId;
    private String question;
    private LocalDateTime createdAt;
}