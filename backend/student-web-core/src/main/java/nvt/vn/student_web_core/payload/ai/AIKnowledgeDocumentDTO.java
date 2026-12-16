package nvt.vn.student_web_core.payload.ai;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AIKnowledgeDocumentDTO {

    private Long documentId;

    private String title;

    private String fileName;

    private String fileUrl;

    private String fileType;

    private String category;

    private Integer version;

    private String status;

    private String uploadedByName;

    private String approvedByName;

    private LocalDateTime approvedAt;

    private LocalDateTime createdAt;

    private Long chunkCount;

    private String description;
}
