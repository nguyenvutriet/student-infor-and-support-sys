
package nvt.vn.student_web_core.model.ai;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "ai_knowledge_chunks",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_document_chunk_index",
                        columnNames = {"document_id", "chunk_index"}
                ),
                @UniqueConstraint(
                        name = "uk_knowledge_chunk_vector",
                        columnNames = {"vector_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AIKnowledgeChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long chunkId;

    // Tài liệu gốc chứa đoạn nội dung này
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private AIKnowledgeDocument document;

    // Thứ tự đoạn trong tài liệu
    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;

    // Nội dung văn bản được trích xuất
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    // Trang chứa nội dung (nếu có)
    private Integer pageNumber;

    // ID vector tương ứng trong Qdrant
    @Column(name = "vector_id", unique = true, length = 100)
    private String vectorId;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
