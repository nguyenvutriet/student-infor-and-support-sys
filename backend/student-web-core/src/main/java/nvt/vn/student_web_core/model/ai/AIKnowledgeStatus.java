
package nvt.vn.student_web_core.model.ai;

public enum AIKnowledgeStatus {
    PENDING,      // Chờ duyệt
    PROCESSING,   // Đang xử lý tài liệu
    APPROVED,     // Đã duyệt và có thể sử dụng
    REJECTED,     // Bị từ chối
    FAILED,       // Xử lý thất bại
    ARCHIVED      // Đã lưu trữ
}
