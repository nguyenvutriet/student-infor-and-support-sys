
package nvt.vn.student_web_core.model.ai;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIImprovementStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_improvement_tasks")
@Getter
@Setter
@NoArgsConstructor
public class AIImprovementTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long taskId;

    // Phản hồi khiến hệ thống cần cải thiện
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feedback_id", nullable = false)
    private AIFeedback feedback;

    // Người được giao xử lý
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    // Loại vấn đề cần cải thiện
    @Column(nullable = false, length = 100)
    private String issueType;

    // Hướng xử lý đề xuất
    @Column(columnDefinition = "TEXT")
    private String proposedSolution;

    // Trạng thái công việc
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AIImprovementStatus status = AIImprovementStatus.PENDING;

    // Kết quả xử lý
    @Column(columnDefinition = "TEXT")
    private String resolutionNote;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
