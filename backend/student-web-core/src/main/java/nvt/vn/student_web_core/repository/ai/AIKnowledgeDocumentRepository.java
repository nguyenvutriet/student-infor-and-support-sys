
package nvt.vn.student_web_core.repository.ai;

import nvt.vn.student_web_core.model.ai.AIKnowledgeDocument;
import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AIKnowledgeDocumentRepository
        extends JpaRepository<AIKnowledgeDocument, Long> {

    // Lấy tài liệu theo trạng thái
    List<AIKnowledgeDocument> findByStatusOrderByCreatedAtDesc(
            AIKnowledgeStatus status
    );

    // Lấy tài liệu đã được duyệt
    List<AIKnowledgeDocument> findByStatus(
            AIKnowledgeStatus status
    );

    // Lấy tài liệu theo danh mục
    List<AIKnowledgeDocument> findByCategory(String category);

    // Tìm tài liệu theo người tải lên
    List<AIKnowledgeDocument> findByUploadedBy_UserId(
            String userId
    );

    // Tìm tài liệu theo ID và trạng thái
    Optional<AIKnowledgeDocument> findByDocumentIdAndStatus(
            Long documentId,
            AIKnowledgeStatus status
    );

    // Tìm kiếm tài liệu theo tên
    List<AIKnowledgeDocument> findByTitleContainingIgnoreCase(
            String title
    );

    // Lấy toàn bộ tài liệu, sắp xếp mới nhất trước
    List<AIKnowledgeDocument> findAllByOrderByCreatedAtDesc();

    // Lấy tài liệu theo danh mục, sắp xếp mới nhất trước
    List<AIKnowledgeDocument> findByCategoryOrderByCreatedAtDesc(
            String category
    );
}
