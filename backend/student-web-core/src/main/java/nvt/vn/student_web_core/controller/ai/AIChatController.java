
package nvt.vn.student_web_core.controller.ai;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIMessage;

import nvt.vn.student_web_core.payload.ai.AIChatRequest;
import nvt.vn.student_web_core.payload.ai.AIChatResponse;
import nvt.vn.student_web_core.payload.ai.AIConversationDTO;
import nvt.vn.student_web_core.payload.ai.AIMessageDTO;

import nvt.vn.student_web_core.service.ai.AIChatService;
import nvt.vn.student_web_core.service.ai.AIConversationService;
import nvt.vn.student_web_core.util.AuthUtil;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import nvt.vn.student_web_core.payload.ai.AIFeedbackRequest;
import nvt.vn.student_web_core.service.ai.AIFeedbackService;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIChatController {

    private final AIChatService chatService;
    private final AIConversationService conversationService;
    private final AuthUtil authUtil;
    private final AIFeedbackService feedbackService;

    /**
     * Gửi câu hỏi và nhận câu trả lời từ AI.
     *
     * Nếu conversationId = null:
     * Tự động tạo cuộc hội thoại mới.
     *
     * Nếu conversationId khác null:
     * Tiếp tục cuộc hội thoại hiện tại.
     */
    @PostMapping("/chat")
    public ResponseEntity<AIChatResponse> chat(
            @Valid @RequestBody AIChatRequest request) {

        // 1. Lấy người dùng đang đăng nhập
        User user = authUtil.loggedInUser();

        // 2. Chuẩn hóa nội dung câu hỏi
        String message = request.getMessage().trim();

        // 3. Lấy conversationId
        Long conversationId = request.getConversationId();

        // 4. Nếu chưa có hội thoại thì tạo mới
        if (conversationId == null) {

            String title = message.length() > 50
                    ? message.substring(0, 50) + "..."
                    : message;

            conversationId = conversationService
                    .createConversation(user, title)
                    .getConversationId();
        }

        // 5. Xử lý câu hỏi bằng RAG
        AIMessage assistantMessage = chatService.chat(
                conversationId,
                user,
                message
        );

        // 6. Chuyển AIMessage thành DTO, bao gồm nguồn tham khảo
        AIMessageDTO assistantMessageDTO =
                conversationService.getMessageDTO(
                        assistantMessage,
                        user
                );

        // 7. Tạo response
        AIChatResponse response = new AIChatResponse();

        response.setConversationId(conversationId);
        response.setAssistantMessage(assistantMessageDTO);

        return ResponseEntity.ok(response);
    }

    /**
     * Lấy danh sách cuộc hội thoại của người dùng.
     */
    @GetMapping("/conversations")
    public ResponseEntity<List<AIConversationDTO>> getConversations() {

        User user = authUtil.loggedInUser();

        List<AIConversationDTO> conversations =
                conversationService.getConversations(user);

        return ResponseEntity.ok(conversations);
    }

    /**
     * Lấy lịch sử tin nhắn của một cuộc hội thoại.
     */
    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<AIMessageDTO>> getMessages(
            @PathVariable Long conversationId) {

        User user = authUtil.loggedInUser();

        List<AIMessageDTO> messages =
                conversationService.getMessages(
                        conversationId,
                        user
                );

        return ResponseEntity.ok(messages);
    }

    /**
     * Tạo cuộc hội thoại mới.
     */
    @PostMapping("/conversations")
    public ResponseEntity<AIConversationDTO> createConversation() {

        User user = authUtil.loggedInUser();

        // 1. Tạo conversation
        var conversation = conversationService.createConversation(
                user,
                "Cuộc trò chuyện mới"
        );

        // 2. Chuyển Entity thành DTO
        AIConversationDTO conversationDTO =
                conversationService.getConversationDTO(
                        conversation.getConversationId(),
                        user
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(conversationDTO);
    }

    /**
     * Sinh viên đánh giá câu trả lời của AI.
     */
    @PostMapping("/feedback")
    public ResponseEntity<Void> submitFeedback(
            @Valid @RequestBody AIFeedbackRequest request
    ) {

        User user = authUtil.loggedInUser();

        feedbackService.submitFeedback(request, user);

        return ResponseEntity.ok().build();
    }
}
