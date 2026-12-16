package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIFaqQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AIFaqQuestionRepository
        extends JpaRepository<AIFaqQuestion, Long> {

    List<AIFaqQuestion> findByFaq_FaqId(Long faqId);

    List<AIFaqQuestion> findByFaq_FaqIdAndFaq_IsActiveTrue(Long faqId);

    boolean existsByQuestionIgnoreCase(String question);

    boolean existsByFaq_FaqIdAndQuestionIgnoreCase(
            Long faqId,
            String question
    );

    void deleteByFaq_FaqId(Long faqId);

    List<AIFaqQuestion> findByFaq_IsActiveTrueOrderByQuestionIdAsc();

    @Query("""
    SELECT q FROM AIFaqQuestion q
    JOIN FETCH q.faq f
    WHERE f.isActive = true
    ORDER BY q.questionId ASC
""")
    List<AIFaqQuestion> findAllQuestionsOfActiveFaqs();
}