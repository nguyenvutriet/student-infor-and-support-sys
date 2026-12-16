package nvt.vn.student_web_core.model.ai;

public enum AIFeedbackReason {
    INACCURATE,  // Thông tin không chính xác
    INCOMPLETE,  // Câu trả lời chưa đầy đủ
    IRRELEVANT,  // Không đúng trọng tâm
    OUTDATED,    // Thông tin lỗi thời
    NO_SOURCE,   // Không có nguồn tham khảo
    OTHER        // Lý do khác
}
