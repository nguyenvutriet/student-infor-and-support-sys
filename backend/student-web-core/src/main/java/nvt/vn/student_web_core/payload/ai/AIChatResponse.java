package nvt.vn.student_web_core.payload.ai;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AIChatResponse {

    private Long conversationId;

    private AIMessageDTO userMessage;

    private AIMessageDTO assistantMessage;
}
