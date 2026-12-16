
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIMessage;
import nvt.vn.student_web_core.model.ai.AIMessageRole;
import nvt.vn.student_web_core.model.ai.AIFeedback;
import nvt.vn.student_web_core.model.ai.AIFeedbackRating;
import nvt.vn.student_web_core.model.ai.AIReviewStatus;

import nvt.vn.student_web_core.payload.ai.AIFeedbackRequest;
import nvt.vn.student_web_core.payload.ai.AIFeedbackAdminDTO;

import nvt.vn.student_web_core.repository.ai.AIFeedbackRepository;
import nvt.vn.student_web_core.repository.ai.AIMessageRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AIFeedbackService {

    private final AIFeedbackRepository feedbackRepository;
    private final AIMessageRepository messageRepository;

    // Sinh viên gửi hoặc cập nhật phản hồi AI
    @Transactional
    public void submitFeedback(
            AIFeedbackRequest request,
            User user
    ) {

        // 1. Kiểm tra mức đánh giá
        if (request.getRating() == null) {
            throw new IllegalArgumentException(
                    "Vui lòng chọn mức độ đánh giá."
            );
        }

        // 2. Tìm tin nhắn thuộc hội thoại của người dùng
        AIMessage message = messageRepository
                .findByMessageIdAndConversation_User_UserId(
                        request.getMessageId(),
                        user.getUserId()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy tin nhắn hoặc bạn không có quyền đánh giá."
                        )
                );

        // 3. Chỉ cho phép đánh giá câu trả lời của AI
        if (message.getSenderType() != AIMessageRole.ASSISTANT) {
            throw new IllegalArgumentException(
                    "Chỉ có thể đánh giá câu trả lời của AI."
            );
        }

        // 4. Kiểm tra lý do nếu đánh giá tiêu cực
        if (request.getRating() == AIFeedbackRating.NEGATIVE
                && request.getReason() == null) {
            throw new IllegalArgumentException(
                    "Vui lòng chọn lý do đánh giá."
            );
        }

        // 5. Tìm đánh giá cũ của người dùng
        AIFeedback feedback = feedbackRepository
                .findByMessage_MessageIdAndUser_UserId(
                        message.getMessageId(),
                        user.getUserId()
                )
                .orElseGet(AIFeedback::new);

        // 6. Gán thông tin đánh giá
        feedback.setMessage(message);
        feedback.setUser(user);
        feedback.setRating(request.getRating());

        if (request.getRating() == AIFeedbackRating.NEGATIVE) {
            feedback.setReason(request.getReason());
            feedback.setComment(
                    request.getComment() == null
                            ? null
                            : request.getComment().trim()
            );
        } else {
            feedback.setReason(null);
            feedback.setComment(null);
        }

        // 7. Đưa phản hồi về trạng thái chờ xử lý
        feedback.setReviewStatus(AIReviewStatus.PENDING);
        feedback.setReviewedBy(null);
        feedback.setReviewedAt(null);

        // 8. Lưu phản hồi
        feedbackRepository.save(feedback);
    }

    // Chuyển Entity sang DTO dành cho Admin
    private AIFeedbackAdminDTO toAdminDTO(AIFeedback feedback) {

        return AIFeedbackAdminDTO.builder()
                .feedbackId(feedback.getFeedbackId())
                .messageId(feedback.getMessage().getMessageId())

                .userId(feedback.getUser().getUserId())
                .userName(feedback.getUser().getFullName())

                .rating(feedback.getRating().name())
                .reason(
                        feedback.getReason() != null
                                ? feedback.getReason().name()
                                : null
                )
                .comment(feedback.getComment())

                .reviewStatus(feedback.getReviewStatus().name())
                .createdAt(feedback.getCreatedAt())

                .questionContent(
                        findQuestionContent(feedback.getMessage())
                )

                .messageContent(feedback.getMessage().getContent())

                .reviewerName(
                        feedback.getReviewedBy() != null
                                ? feedback.getReviewedBy().getFullName()
                                : null
                )
                .reviewedAt(feedback.getReviewedAt())
                .build();
    }

    // Admin lấy toàn bộ danh sách phản hồi
    @Transactional(readOnly = true)
    public List<AIFeedbackAdminDTO> getAllFeedbacks() {

        return feedbackRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toAdminDTO)
                .toList();
    }

    // Admin cập nhật trạng thái xử lý phản hồi
    @Transactional
    public AIFeedbackAdminDTO reviewFeedback(
            Long feedbackId,
            AIReviewStatus reviewStatus,
            User admin
    ) {

        // 1. Tìm phản hồi
        AIFeedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy phản hồi AI."
                        )
                );

        // 2. Kiểm tra dữ liệu đầu vào
        if (reviewStatus == null
                || reviewStatus == AIReviewStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Trạng thái xử lý không hợp lệ."
            );
        }

        if (admin == null) {
            throw new IllegalArgumentException(
                    "Không xác định được người xử lý phản hồi."
            );
        }

        // 3. Cập nhật trạng thái và người xử lý
        feedback.setReviewStatus(reviewStatus);
        feedback.setReviewedBy(admin);
        feedback.setReviewedAt(LocalDateTime.now());

        // 4. Lưu và trả về DTO
        return toAdminDTO(feedbackRepository.save(feedback));
    }

    private String findQuestionContent(AIMessage aiMessage) {

        return messageRepository
                .findFirstByConversation_ConversationIdAndSenderTypeAndMessageIdLessThanOrderByMessageIdDesc(
                        aiMessage.getConversation().getConversationId(),
                        AIMessageRole.USER,
                        aiMessage.getMessageId()
                )
                .map(AIMessage::getContent)
                .orElse(null);
    }
}
