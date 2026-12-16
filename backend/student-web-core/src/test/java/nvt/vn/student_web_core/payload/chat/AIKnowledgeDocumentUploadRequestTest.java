package nvt.vn.student_web_core.payload.chat;

import nvt.vn.student_web_core.payload.ai.AIKnowledgeDocumentUploadRequest;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AIKnowledgeDocumentUploadRequestTest {
    @Test void gettersAndSetters_work() {
        AIKnowledgeDocumentUploadRequest request = new AIKnowledgeDocumentUploadRequest();
        request.setTitle("Quy chế đào tạo");
        request.setCategory("Quy chế");
        request.setDescription("Tài liệu chính thức");
        assertEquals("Quy chế đào tạo", request.getTitle());
        assertEquals("Quy chế", request.getCategory());
        assertEquals("Tài liệu chính thức", request.getDescription());
    }

    @Test void optionalDescriptionCanBeNull() {
        AIKnowledgeDocumentUploadRequest request = new AIKnowledgeDocumentUploadRequest();
        assertNull(request.getDescription());
    }
}
