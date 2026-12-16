
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.model.ai.AIFaqCategory;
import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqCategoryRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqCategoryResponse;
import nvt.vn.student_web_core.repository.ai.AIFaqCategoryRepository;
import nvt.vn.student_web_core.repository.ai.AIFaqRepository;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AIFaqCategoryService {

    private final AIFaqCategoryRepository categoryRepository;
    private final AIFaqRepository faqRepository;

    // Admin: Lấy tất cả danh mục
    @Transactional(readOnly = true)
    public List<AIFaqCategoryResponse> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Sinh viên: Lấy danh mục đang hoạt động
    @Transactional(readOnly = true)
    public List<AIFaqCategoryResponse> getActiveCategories() {
        return categoryRepository
                .findByIsActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Lấy chi tiết danh mục
    @Transactional(readOnly = true)
    public AIFaqCategoryResponse getCategoryById(Long categoryId) {
        return toResponse(findCategoryById(categoryId));
    }

    // Thêm danh mục
    public AIFaqCategoryResponse createCategory(
            AIFaqCategoryRequest request
    ) {
        String name = request.getName().trim();

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                    "Tên danh mục đã tồn tại"
            );
        }

        AIFaqCategory category = AIFaqCategory.builder()
                .name(name)
                .description(request.getDescription())
                .isActive(request.getIsActive() != null
                        ? request.getIsActive() : true)
                .displayOrder(request.getDisplayOrder() != null
                        ? request.getDisplayOrder() : 0)
                .build();

        return toResponse(categoryRepository.save(category));
    }

    // Cập nhật danh mục
    public AIFaqCategoryResponse updateCategory(
            Long categoryId,
            AIFaqCategoryRequest request
    ) {
        AIFaqCategory category = findCategoryById(categoryId);
        String name = request.getName().trim();

        if (categoryRepository.existsByNameIgnoreCaseAndCategoryIdNot(
                name, categoryId)) {
            throw new IllegalArgumentException(
                    "Tên danh mục đã tồn tại"
            );
        }

        category.setName(name);
        category.setDescription(request.getDescription());

        if (request.getIsActive() != null) {
            category.setIsActive(request.getIsActive());
        }

        if (request.getDisplayOrder() != null) {
            category.setDisplayOrder(request.getDisplayOrder());
        }

        return toResponse(categoryRepository.save(category));
    }

    // Xóa mềm danh mục
    public void deleteCategory(Long categoryId) {
        AIFaqCategory category = findCategoryById(categoryId);

        long activeFaqCount =
                faqRepository.countByCategory_CategoryIdAndIsActiveTrue(
                        categoryId
                );

        if (activeFaqCount > 0) {
            throw new IllegalArgumentException(
                    "Không thể xóa danh mục đang chứa FAQ hoạt động"
            );
        }

        category.setIsActive(false);
        categoryRepository.save(category);
    }

    // Bật / tắt danh mục
    public AIFaqCategoryResponse toggleCategoryStatus(Long categoryId) {
        AIFaqCategory category = findCategoryById(categoryId);

        boolean newStatus = !Boolean.TRUE.equals(
                category.getIsActive()
        );

        if (!newStatus) {
            long activeFaqCount =
                    faqRepository.countByCategory_CategoryIdAndIsActiveTrue(
                            categoryId
                    );

            if (activeFaqCount > 0) {
                throw new IllegalArgumentException(
                        "Danh mục vẫn còn FAQ đang hoạt động"
                );
            }
        }

        category.setIsActive(newStatus);

        return toResponse(categoryRepository.save(category));
    }

    private AIFaqCategory findCategoryById(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Không tìm thấy danh mục FAQ có ID: " + categoryId
                ));
    }

    private AIFaqCategoryResponse toResponse(
            AIFaqCategory category
    ) {
        long faqCount =
                faqRepository.countByCategory_CategoryIdAndIsActiveTrue(
                        category.getCategoryId()
                );

        return AIFaqCategoryResponse.builder()
                .categoryId(category.getCategoryId())
                .name(category.getName())
                .description(category.getDescription())
                .isActive(category.getIsActive())
                .displayOrder(category.getDisplayOrder())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .faqCount(faqCount)
                .build();
    }
}
