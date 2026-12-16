package nvt.vn.student_web_core.payload.ai;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class AIMessageDTO {

    private Long messageId;

    private String senderType;

    private String content;

    private String modelName;

    private LocalDateTime createdAt;

    // Nguồn tham khảo của câu trả lời
    private List<AISourceDTO> sources = new ArrayList<>();

    // Người dùng hiện tại đã đánh giá tin nhắn chưa
    private Boolean feedbackSubmitted;

    // Đánh giá của người dùng hiện tại, nếu có
    private String feedbackRating;
}
