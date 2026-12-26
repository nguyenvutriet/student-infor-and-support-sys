package nvt.vn.student_web_core.payload.chat;

import nvt.vn.student_web_core.payload.ai.AIKnowledgeDocumentDTO;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class AIKnowledgeDocumentDTOTest {
    @Test void gettersAndSetters_work() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 9, 30);
        AIKnowledgeDocumentDTO dto = new AIKnowledgeDocumentDTO();
        dto.setDocumentId(7L);
        dto.setTitle("Quy chế");
        dto.setFileName("quyche.pdf");
        dto.setFileUrl("https://example.test/quyche.pdf");
        dto.setFileType("PDF");
        dto.setCategory("Quy chế");
        dto.setVersion(2);
        dto.setStatus("APPROVED");
        dto.setUploadedByName("Admin");
        dto.setApprovedByName("Staff");
        dto.setApprovedAt(now);
        dto.setCreatedAt(now);
        dto.setChunkCount(20L);
        dto.setDescription("Tài liệu đào tạo");
        assertEquals(7L, dto.getDocumentId());
        assertEquals("Quy chế", dto.getTitle());
        assertEquals("quyche.pdf", dto.getFileName());
        assertEquals("https://example.test/quyche.pdf", dto.getFileUrl());
        assertEquals("PDF", dto.getFileType());
        assertEquals("Quy chế", dto.getCategory());
        assertEquals(2, dto.getVersion());
        assertEquals("APPROVED", dto.getStatus());
        assertEquals("Admin", dto.getUploadedByName());
        assertEquals("Staff", dto.getApprovedByName());
        assertEquals(now, dto.getApprovedAt());
        assertEquals(now, dto.getCreatedAt());
        assertEquals(20L, dto.getChunkCount());
        assertEquals("Tài liệu đào tạo", dto.getDescription());
    }
}
