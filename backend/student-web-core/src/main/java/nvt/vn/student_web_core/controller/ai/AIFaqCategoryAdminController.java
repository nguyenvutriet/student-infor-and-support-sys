
package nvt.vn.student_web_core.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqCategoryRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqCategoryResponse;
import nvt.vn.student_web_core.service.ai.AIFaqCategoryService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai/faq-categories")
@RequiredArgsConstructor
public class AIFaqCategoryAdminController {

    private final AIFaqCategoryService categoryService;

    // Lấy tất cả danh mục
    @GetMapping
    public ResponseEntity<List<AIFaqCategoryResponse>> getAllCategories() {
        return ResponseEntity.ok(
                categoryService.getAllCategories()
        );
    }

    // Lấy danh mục theo ID
    @GetMapping("/{categoryId}")
    public ResponseEntity<AIFaqCategoryResponse> getCategoryById(
            @PathVariable Long categoryId
    ) {
        return ResponseEntity.ok(
                categoryService.getCategoryById(categoryId)
        );
    }

    // Thêm danh mục
    @PostMapping
    public ResponseEntity<AIFaqCategoryResponse> createCategory(
            @Valid @RequestBody AIFaqCategoryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryService.createCategory(request));
    }

    // Cập nhật danh mục
    @PutMapping("/{categoryId}")
    public ResponseEntity<AIFaqCategoryResponse> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody AIFaqCategoryRequest request
    ) {
        return ResponseEntity.ok(
                categoryService.updateCategory(categoryId, request)
        );
    }

    // Xóa mềm danh mục
    @DeleteMapping("/{categoryId}")
    public ResponseEntity<Void> deleteCategory(
            @PathVariable Long categoryId
    ) {
        categoryService.deleteCategory(categoryId);
        return ResponseEntity.noContent().build();
    }

    // Bật / tắt danh mục
    @PatchMapping("/{categoryId}/toggle")
    public ResponseEntity<AIFaqCategoryResponse> toggleCategoryStatus(
            @PathVariable Long categoryId
    ) {
        return ResponseEntity.ok(
                categoryService.toggleCategoryStatus(categoryId)
        );
    }
}
