package nvt.vn.student_web_core.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqQuestionRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqQuestionResponse;
import nvt.vn.student_web_core.service.ai.AIFaqQuestionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai/faqs/{faqId}/questions")
@RequiredArgsConstructor
public class AIFaqQuestionAdminController {

    private final AIFaqQuestionService questionService;

    // Lấy danh sách câu hỏi tương đương
    @GetMapping
    public ResponseEntity<List<AIFaqQuestionResponse>> getQuestions(
            @PathVariable Long faqId
    ) {
        return ResponseEntity.ok(
                questionService.getQuestions(faqId)
        );
    }

    // Thêm câu hỏi tương đương
    @PostMapping
    public ResponseEntity<AIFaqQuestionResponse> createQuestion(
            @PathVariable Long faqId,
            @Valid @RequestBody AIFaqQuestionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(questionService.createQuestion(faqId, request));
    }

    // Xóa câu hỏi tương đương
    @DeleteMapping("/{questionId}")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable Long faqId,
            @PathVariable Long questionId
    ) {
        questionService.deleteQuestion(faqId, questionId);
        return ResponseEntity.noContent().build();
    }
}