
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.model.ai.AIFaq;
import nvt.vn.student_web_core.model.ai.AIFaqCategory;
import nvt.vn.student_web_core.model.ai.AIFaqQuestion;
import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.repository.ai.AIFaqQuestionRepository;
import nvt.vn.student_web_core.repository.ai.AIFaqRepository;
import nvt.vn.student_web_core.repository.ai.AIFaqCategoryRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AIFaqService {

    private final AIFaqRepository faqRepository;
    private final AIFaqCategoryRepository categoryRepository;
    private final AIFaqQuestionRepository questionRepository;

    // Admin: Lấy tất cả FAQ
    @Transactional(readOnly = true)
    public List<AIFaqResponse> getAllFaqs() {

        return faqRepository.findAllWithCategory()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Sinh viên: Lấy FAQ đang hoạt động
    @Transactional(readOnly = true)
    public List<AIFaqResponse> getActiveFaqs() {
        return faqRepository.findAllActiveWithCategory()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Lấy FAQ theo ID
    @Transactional(readOnly = true)
    public AIFaqResponse getFaqById(Long faqId) {
        AIFaq faq = findFaqById(faqId);
        return toResponse(faq);
    }

    // Lấy FAQ theo danh mục
    @Transactional(readOnly = true)
    public List<AIFaqResponse> getFaqsByCategory(Long categoryId) {
        return faqRepository
                .findByCategory_CategoryIdAndIsActiveTrueOrderByDisplayOrderAsc(
                        categoryId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Thêm FAQ
    public AIFaqResponse createFaq(AIFaqRequest request) {

        String question = request.getQuestion().trim();

        if (faqRepository.existsByQuestionIgnoreCase(question)) {
            throw new IllegalArgumentException(
                    "Câu hỏi FAQ đã tồn tại"
            );
        }

        AIFaqCategory category = findCategoryById(
                request.getCategoryId()
        );

        AIFaq faq = AIFaq.builder()
                .question(question)
                .answer(request.getAnswer().trim())
                .category(category)
                .isActive(request.getIsActive() != null
                        ? request.getIsActive() : true)
                .displayOrder(request.getDisplayOrder() != null
                        ? request.getDisplayOrder() : 0)
                .build();

        return toResponse(faqRepository.save(faq));
    }

    // Cập nhật FAQ
    public AIFaqResponse updateFaq(
            Long faqId,
            AIFaqRequest request
    ) {
        AIFaq faq = findFaqById(faqId);

        String question = request.getQuestion().trim();

        if (faqRepository.existsByQuestionIgnoreCaseAndFaqIdNot(
                question, faqId)) {
            throw new IllegalArgumentException(
                    "Câu hỏi FAQ đã tồn tại"
            );
        }

        AIFaqCategory category = findCategoryById(
                request.getCategoryId()
        );

        faq.setQuestion(question);
        faq.setAnswer(request.getAnswer().trim());
        faq.setCategory(category);

        if (request.getIsActive() != null) {
            faq.setIsActive(request.getIsActive());
        }

        if (request.getDisplayOrder() != null) {
            faq.setDisplayOrder(request.getDisplayOrder());
        }

        return toResponse(faqRepository.save(faq));
    }

    // Xóa mềm FAQ
    public void deleteFaq(Long faqId) {
        AIFaq faq = findFaqById(faqId);
        faq.setIsActive(false);
        faqRepository.save(faq);
    }

    // Bật / tắt FAQ
    public AIFaqResponse toggleFaqStatus(Long faqId) {
        AIFaq faq = findFaqById(faqId);

        faq.setIsActive(!Boolean.TRUE.equals(faq.getIsActive()));

        return toResponse(faqRepository.save(faq));
    }

    // Tìm kiếm FAQ
    @Transactional(readOnly = true)
    public List<AIFaqResponse> searchFaqs(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return getActiveFaqs();
        }

        return faqRepository
                .findByQuestionContainingIgnoreCaseAndIsActiveTrue(
                        keyword.trim()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Tìm FAQ theo ID
    private AIFaq findFaqById(Long faqId) {
        return faqRepository.findById(faqId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Không tìm thấy FAQ có ID: " + faqId
                ));
    }

    // Tìm danh mục theo ID
    private AIFaqCategory findCategoryById(Long categoryId) {
        AIFaqCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Không tìm thấy danh mục FAQ có ID: " + categoryId
                ));

        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new IllegalArgumentException(
                    "Danh mục FAQ đã bị vô hiệu hóa"
            );
        }

        return category;
    }

    // Chuyển Entity sang Response DTO
    private AIFaqResponse toResponse(AIFaq faq) {
        return AIFaqResponse.builder()
                .faqId(faq.getFaqId())
                .question(faq.getQuestion())
                .answer(faq.getAnswer())
                .categoryId(
                        faq.getCategory() != null
                                ? faq.getCategory().getCategoryId()
                                : null
                )
                .categoryName(
                        faq.getCategory() != null
                                ? faq.getCategory().getName()
                                : null
                )
                .isActive(faq.getIsActive())
                .displayOrder(faq.getDisplayOrder())
                .createdAt(faq.getCreatedAt())
                .updatedAt(faq.getUpdatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public Optional<AIFaqResponse> findMatchingFaq(String question) {

        String normalizedQuestion = normalizeQuestion(question);

        if (normalizedQuestion.isBlank()) {
            return Optional.empty();
        }

        // 1. Kiểm tra câu hỏi chính
        Optional<AIFaqResponse> matchedFaq = getActiveFaqs()
                .stream()
                .filter(faq ->
                        normalizeQuestion(faq.getQuestion())
                                .equals(normalizedQuestion)
                )
                .findFirst();

        if (matchedFaq.isPresent()) {
            return matchedFaq;
        }

        // 2. Kiểm tra câu hỏi tương đương
        List<AIFaqQuestion> variations =
                questionRepository.findAllQuestionsOfActiveFaqs();

        return variations.stream()
                .filter(item ->
                        normalizeQuestion(item.getQuestion())
                                .equals(normalizedQuestion)
                )
                .map(item -> toResponse(item.getFaq()))
                .findFirst();
    }

    private String normalizeQuestion(String question) {

        if (question == null) {
            return "";
        }

        return question
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .replaceAll("[?!.]+$", "");
    }
}
