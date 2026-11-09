
package nvt.vn.student_web_core.model.ai;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIFeedbackRating;
import nvt.vn.student_web_core.model.ai.AIFeedbackReason;
import nvt.vn.student_web_core.model.ai.AIReviewStatus;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "ai_feedbacks",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_ai_feedback_message_user",
                        columnNames = {"message_id", "user_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AIFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long feedbackId;

    // Tin nhắn AI được đánh giá
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private AIMessage message;

    // Người gửi đánh giá
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Đánh giá tích cực hoặc tiêu cực
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AIFeedbackRating rating;

    // Lý do đánh giá
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AIFeedbackReason reason;

    // Nội dung góp ý
    @Column(columnDefinition = "TEXT")
    private String comment;

    // Trạng thái xử lý phản hồi
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AIReviewStatus reviewStatus = AIReviewStatus.PENDING;

    // Admin/Staff xử lý phản hồi
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    private LocalDateTime reviewedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
