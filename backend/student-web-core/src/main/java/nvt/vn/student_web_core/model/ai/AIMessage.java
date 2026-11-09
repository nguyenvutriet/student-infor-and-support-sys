
package nvt.vn.student_web_core.model.ai;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import nvt.vn.student_web_core.model.ai.AIMessageRole;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_messages")
@Getter
@Setter
@NoArgsConstructor
public class AIMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long messageId;

    // Cuộc hội thoại chứa tin nhắn
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private AIConversation conversation;

    // Người gửi hoặc AI
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AIMessageRole senderType;

    // Nội dung tin nhắn
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    // Tên model AI được sử dụng
    private String modelName;

    // Số token sử dụng
    private Integer tokenUsage;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
