
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIFaqCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AIFaqCategoryRepository
        extends JpaRepository<AIFaqCategory, Long> {

    // Lấy danh mục đang hoạt động
    List<AIFaqCategory> findByIsActiveTrueOrderByDisplayOrderAsc();

    // Tìm danh mục theo tên
    Optional<AIFaqCategory> findByNameIgnoreCase(String name);

    // Kiểm tra tên danh mục đã tồn tại
    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndCategoryIdNot(
            String name, Long categoryId
    );
}
