package nvt.vn.student_web_core.payload.ai;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AIConversationDTO {

    private Long conversationId;

    private String title;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Nội dung tin nhắn gần nhất
    private String lastMessage;

    // Số lượng tin nhắn
    private Long messageCount;
}
