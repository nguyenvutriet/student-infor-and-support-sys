
package nvt.vn.student_web_core.model.ai;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ai_knowledge_documents")
@Getter
@Setter
@NoArgsConstructor
public class AIKnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long documentId;

    // Tên tài liệu
    @Column(nullable = false, length = 255)
    private String title;

    // Tên file gốc
    @Column(nullable = false, length = 255)
    private String fileName;

    // Đường dẫn file trên Cloudinary hoặc storage
    @Column(nullable = false, length = 1000)
    private String fileUrl;

    // Định dạng: PDF, DOCX, DOC, TXT
    @Column(length = 20)
    private String fileType;

    // Nhóm kiến thức
    @Column(length = 100)
    private String category;

    // Phiên bản tài liệu
    @Column(nullable = false)
    private Integer version = 1;

    // Trạng thái xử lý và phê duyệt
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AIKnowledgeStatus status = AIKnowledgeStatus.PENDING;

    // Người tải tài liệu lên
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    // Admin phê duyệt tài liệu
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    private LocalDateTime approvedAt;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Các đoạn nội dung được trích xuất
    @OneToMany(
            mappedBy = "document",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("chunkIndex ASC")
    private List<AIKnowledgeChunk> chunks = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
