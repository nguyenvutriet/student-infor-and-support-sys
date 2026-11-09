
package nvt.vn.student_web_core.model.ai;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "ai_message_sources",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_message_chunk",
                        columnNames = {"message_id", "chunk_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class AIMessageSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long sourceId;

    // Câu trả lời AI sử dụng nguồn này
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private AIMessage message;

    // Đoạn kiến thức được sử dụng
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chunk_id", nullable = false)
    private AIKnowledgeChunk chunk;

    // Điểm liên quan do hệ thống tìm kiếm trả về
    private Double relevanceScore;

    // Thứ tự nguồn được sử dụng
    private Integer sourceOrder;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
