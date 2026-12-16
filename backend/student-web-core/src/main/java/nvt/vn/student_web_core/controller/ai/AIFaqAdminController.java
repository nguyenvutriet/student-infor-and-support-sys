
package nvt.vn.student_web_core.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.service.ai.AIFaqService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai/faqs")
@RequiredArgsConstructor
public class AIFaqAdminController {

    private final AIFaqService faqService;

    // Lấy tất cả FAQ
    @GetMapping
    public ResponseEntity<List<AIFaqResponse>> getAllFaqs() {
        return ResponseEntity.ok(faqService.getAllFaqs());
    }

    // Lấy FAQ theo ID
    @GetMapping("/{faqId}")
    public ResponseEntity<AIFaqResponse> getFaqById(
            @PathVariable Long faqId
    ) {
        return ResponseEntity.ok(faqService.getFaqById(faqId));
    }

    // Tìm kiếm FAQ
    @GetMapping("/search")
    public ResponseEntity<List<AIFaqResponse>> searchFaqs(
            @RequestParam String keyword
    ) {
        return ResponseEntity.ok(faqService.searchFaqs(keyword));
    }

    // Thêm FAQ
    @PostMapping
    public ResponseEntity<AIFaqResponse> createFaq(
            @Valid @RequestBody AIFaqRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(faqService.createFaq(request));
    }

    // Cập nhật FAQ
    @PutMapping("/{faqId}")
    public ResponseEntity<AIFaqResponse> updateFaq(
            @PathVariable Long faqId,
            @Valid @RequestBody AIFaqRequest request
    ) {
        return ResponseEntity.ok(
                faqService.updateFaq(faqId, request)
        );
    }

    // Xóa mềm FAQ
    @DeleteMapping("/{faqId}")
    public ResponseEntity<Void> deleteFaq(
            @PathVariable Long faqId
    ) {
        faqService.deleteFaq(faqId);
        return ResponseEntity.noContent().build();
    }

    // Bật / tắt FAQ
    @PatchMapping("/{faqId}/toggle")
    public ResponseEntity<AIFaqResponse> toggleFaqStatus(
            @PathVariable Long faqId
    ) {
        return ResponseEntity.ok(
                faqService.toggleFaqStatus(faqId)
        );
    }
}
