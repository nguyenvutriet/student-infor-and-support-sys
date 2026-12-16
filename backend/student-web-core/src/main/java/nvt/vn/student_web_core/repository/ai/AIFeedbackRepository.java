
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIFeedback;
import nvt.vn.student_web_core.model.ai.AIReviewStatus;
import nvt.vn.student_web_core.model.ai.AIFeedbackRating;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AIFeedbackRepository
        extends JpaRepository<AIFeedback, Long> {

    // Kiểm tra người dùng đã đánh giá tin nhắn chưa
    boolean existsByMessage_MessageIdAndUser_UserId(
            Long messageId,
            String userId
    );

    // Tìm đánh giá của một người dùng cho một tin nhắn
    Optional<AIFeedback> findByMessage_MessageIdAndUser_UserId(
            Long messageId,
            String userId
    );

    // Lấy danh sách đánh giá theo trạng thái xử lý
    List<AIFeedback> findByReviewStatusOrderByCreatedAtDesc(
            AIReviewStatus reviewStatus
    );

    // Lấy đánh giá tiêu cực
    List<AIFeedback> findByRatingOrderByCreatedAtDesc(
            AIFeedbackRating rating
    );

    // Đếm số đánh giá theo loại
    long countByRating(AIFeedbackRating rating);

    // Đếm số đánh giá đang chờ xử lý
    long countByReviewStatus(AIReviewStatus reviewStatus);

    @EntityGraph(attributePaths = {
            "message",
            "user",
            "reviewedBy"
    })
    List<AIFeedback> findAllByOrderByCreatedAtDesc();
}
