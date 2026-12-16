
package nvt.vn.student_web_core.controller.ai;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.payload.ai.AIKnowledgeDocumentDTO;
import nvt.vn.student_web_core.payload.ai.AIKnowledgeDocumentUploadRequest;
import nvt.vn.student_web_core.service.ai.AIKnowledgeDocumentService;
import nvt.vn.student_web_core.util.AuthUtil;
import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/ai/documents")
@RequiredArgsConstructor
public class AIKnowledgeDocumentController {

    private final AIKnowledgeDocumentService documentService;
    private final AuthUtil authUtil;

    // Upload tài liệu kiến thức AI
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AIKnowledgeDocumentDTO> uploadDocument(
            @RequestPart("file") MultipartFile file,
            @Valid @RequestPart("data")
            AIKnowledgeDocumentUploadRequest request
    ) {

        User uploader = authUtil.loggedInUser();

        AIKnowledgeDocumentDTO result =
                documentService.uploadDocument(file, request, uploader);

        return ResponseEntity.ok(result);
    }

    // Admin phê duyệt tài liệu
    @PostMapping("/{documentId}/approve")
    public ResponseEntity<AIKnowledgeDocumentDTO> approveDocument(
            @PathVariable Long documentId
    ) {
        User admin = authUtil.loggedInUser();

        AIKnowledgeDocumentDTO result =
                documentService.approveDocument(documentId, admin);

        return ResponseEntity.ok(result);
    }

    // Admin từ chối tài liệu
    @PostMapping("/{documentId}/reject")
    public ResponseEntity<AIKnowledgeDocumentDTO> rejectDocument(
            @PathVariable Long documentId
    ) {
        User admin = authUtil.loggedInUser();

        AIKnowledgeDocumentDTO result =
                documentService.rejectDocument(documentId, admin);

        return ResponseEntity.ok(result);
    }

    // Admin lưu trữ tài liệu
    @PostMapping("/{documentId}/archive")
    public ResponseEntity<AIKnowledgeDocumentDTO> archiveDocument(
            @PathVariable Long documentId
    ) {

        AIKnowledgeDocumentDTO result =
                documentService.archiveDocument(documentId);

        return ResponseEntity.ok(result);
    }

    // 1. Lấy tất cả tài liệu
    @GetMapping
    public ResponseEntity<List<AIKnowledgeDocumentDTO>> getAllDocuments() {

        return ResponseEntity.ok(
                documentService.getAllDocuments()
        );
    }

    // 2. Lọc tài liệu theo trạng thái
    @GetMapping("/status/{status}")
    public ResponseEntity<List<AIKnowledgeDocumentDTO>> getDocumentsByStatus(
            @PathVariable AIKnowledgeStatus status
    ) {

        return ResponseEntity.ok(
                documentService.getDocumentsByStatus(status)
        );
    }

    // 3. Xem chi tiết tài liệu
    @GetMapping("/{documentId}")
    public ResponseEntity<AIKnowledgeDocumentDTO> getDocument(
            @PathVariable Long documentId
    ) {

        return ResponseEntity.ok(
                documentService.getDocument(documentId)
        );
    }



}
