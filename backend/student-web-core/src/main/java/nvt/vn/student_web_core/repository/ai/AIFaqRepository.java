
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIFaq;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AIFaqRepository extends JpaRepository<AIFaq, Long> {

    // Lấy tất cả FAQ đang hoạt động
    List<AIFaq> findByIsActiveTrueOrderByDisplayOrderAsc();

    // Lấy FAQ theo danh mục
    List<AIFaq> findByCategory_CategoryIdAndIsActiveTrueOrderByDisplayOrderAsc(
            Long categoryId
    );

    // Lấy FAQ theo ID và trạng thái hoạt động
    Optional<AIFaq> findByFaqIdAndIsActiveTrue(Long faqId);

    // Tìm kiếm FAQ theo nội dung câu hỏi
    List<AIFaq> findByQuestionContainingIgnoreCaseAndIsActiveTrue(
            String keyword
    );

    // Kiểm tra câu hỏi đã tồn tại chưa
    boolean existsByQuestionIgnoreCase(String question);

    // Lấy FAQ đang hoạt động cùng danh mục
    @Query("""
        SELECT f FROM AIFaq f
        LEFT JOIN FETCH f.category
        WHERE f.isActive = true
        ORDER BY f.displayOrder ASC
    """)
    List<AIFaq> findAllActiveWithCategory();

    boolean existsByQuestionIgnoreCaseAndFaqIdNot(
            String question, Long faqId
    );

    long countByCategory_CategoryIdAndIsActiveTrue(Long categoryId);

    @Query("""
    SELECT f FROM AIFaq f
    LEFT JOIN FETCH f.category
    ORDER BY f.displayOrder ASC
""")
    List<AIFaq> findAllWithCategory();
}
