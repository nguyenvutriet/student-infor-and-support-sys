
package nvt.vn.student_web_core.controller.ai;

import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqCategoryResponse;
import nvt.vn.student_web_core.service.ai.AIFaqService;
import nvt.vn.student_web_core.service.ai.AIFaqCategoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/faqs")
@RequiredArgsConstructor
public class AIFaqController {

    private final AIFaqService faqService;
    private final AIFaqCategoryService categoryService;

    // Lấy tất cả FAQ đang hoạt động
    @GetMapping
    public ResponseEntity<List<AIFaqResponse>> getActiveFaqs() {
        return ResponseEntity.ok(
                faqService.getActiveFaqs()
        );
    }

    // Lấy FAQ theo danh mục
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<AIFaqResponse>> getFaqsByCategory(
            @PathVariable Long categoryId
    ) {
        return ResponseEntity.ok(
                faqService.getFaqsByCategory(categoryId)
        );
    }

    // Tìm kiếm FAQ
    @GetMapping("/search")
    public ResponseEntity<List<AIFaqResponse>> searchFaqs(
            @RequestParam String keyword
    ) {
        return ResponseEntity.ok(
                faqService.searchFaqs(keyword)
        );
    }

    // Lấy danh mục FAQ đang hoạt động
    @GetMapping("/categories")
    public ResponseEntity<List<AIFaqCategoryResponse>> getCategories() {
        return ResponseEntity.ok(
                categoryService.getActiveCategories()
        );
    }
}
