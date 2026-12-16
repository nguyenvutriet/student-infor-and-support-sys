package nvt.vn.student_web_core.model.ai;

public enum AIReviewStatus {
    PENDING,     // Chờ Admin/Staff xem xét
    REVIEWED,    // Đã xem xét
    RESOLVED,    // Đã xử lý
    REJECTED     // Không chấp nhận phản hồi
}
