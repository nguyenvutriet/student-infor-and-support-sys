package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;
import nvt.vn.student_web_core.model.ai.AIFaq;
import nvt.vn.student_web_core.model.ai.AIFaqQuestion;
import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqQuestionRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqQuestionResponse;
import nvt.vn.student_web_core.repository.ai.AIFaqQuestionRepository;
import nvt.vn.student_web_core.repository.ai.AIFaqRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AIFaqQuestionService {

    private final AIFaqQuestionRepository questionRepository;
    private final AIFaqRepository faqRepository;

    // Lấy danh sách câu hỏi tương đương của một FAQ
    @Transactional(readOnly = true)
    public List<AIFaqQuestionResponse> getQuestions(Long faqId) {

        AIFaq faq = findFaq(faqId);

        return questionRepository.findByFaq_FaqId(faq.getFaqId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Thêm câu hỏi tương đương
    @Transactional
    public AIFaqQuestionResponse createQuestion(
            Long faqId,
            AIFaqQuestionRequest request
    ) {

        AIFaq faq = findFaq(faqId);

        String question = request.getQuestion().trim();

        if (questionRepository.existsByQuestionIgnoreCase(question)) {
            throw new IllegalArgumentException(
                    "Câu hỏi tương đương này đã tồn tại"
            );
        }

        AIFaqQuestion faqQuestion = AIFaqQuestion.builder()
                .faq(faq)
                .question(question)
                .build();

        return toResponse(questionRepository.save(faqQuestion));
    }

    // Xóa câu hỏi tương đương
    @Transactional
    public void deleteQuestion(Long faqId, Long questionId) {

        AIFaq faq = findFaq(faqId);

        AIFaqQuestion question = questionRepository
                .findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy câu hỏi tương đương"
                ));

        if (!question.getFaq().getFaqId().equals(faq.getFaqId())) {
            throw new IllegalArgumentException(
                    "Câu hỏi không thuộc FAQ này"
            );
        }

        questionRepository.delete(question);
    }

    private AIFaq findFaq(Long faqId) {
        return faqRepository.findById(faqId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy FAQ có ID: " + faqId
                ));
    }

    private AIFaqQuestionResponse toResponse(AIFaqQuestion question) {

        return AIFaqQuestionResponse.builder()
                .questionId(question.getQuestionId())
                .faqId(question.getFaq().getFaqId())
                .question(question.getQuestion())
                .createdAt(question.getCreatedAt())
                .build();
    }
}