
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIImprovementTask;
import nvt.vn.student_web_core.model.ai.AIImprovementStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AIImprovementTaskRepository
        extends JpaRepository<AIImprovementTask, Long> {

    // Lấy nhiệm vụ theo trạng thái
    List<AIImprovementTask> findByStatusOrderByCreatedAtDesc(
            AIImprovementStatus status
    );

    // Lấy nhiệm vụ được giao cho một nhân viên
    List<AIImprovementTask> findByAssignedTo_UserId(
            String userId
    );

    // Lấy nhiệm vụ theo phản hồi
    List<AIImprovementTask> findByFeedback_FeedbackId(
            Long feedbackId
    );

    // Đếm nhiệm vụ theo trạng thái
    long countByStatus(AIImprovementStatus status);

    // Lấy nhiệm vụ chưa được phân công
    List<AIImprovementTask> findByAssignedToIsNull();
}
