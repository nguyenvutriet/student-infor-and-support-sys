
package nvt.vn.student_web_core.service.ai;

import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIKnowledgeDocument;
import nvt.vn.student_web_core.model.ai.AIKnowledgeStatus;
import nvt.vn.student_web_core.payload.ai.AIKnowledgeDocumentDTO;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeDocumentRepository;
import nvt.vn.student_web_core.payload.ai.AIKnowledgeDocumentUploadRequest;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AIKnowledgeDocumentService {

    private final AIKnowledgeDocumentRepository documentRepository;
    private final AIKnowledgeDocumentProcessingService processingService;
    private final AICloudinaryService aiCloudinaryService;
    // Chuyển Entity sang DTO
    private AIKnowledgeDocumentDTO toDTO(AIKnowledgeDocument document) {

        AIKnowledgeDocumentDTO dto = new AIKnowledgeDocumentDTO();

        dto.setDocumentId(document.getDocumentId());
        dto.setTitle(document.getTitle());
        dto.setFileName(document.getFileName());
        dto.setFileUrl(document.getFileUrl());
        dto.setFileType(document.getFileType());
        dto.setCategory(document.getCategory());
        dto.setVersion(document.getVersion());

        dto.setStatus(
                document.getStatus() != null
                        ? document.getStatus().name()
                        : null
        );

        dto.setUploadedByName(
                document.getUploadedBy() != null
                        ? document.getUploadedBy().getFullName()
                        : null
        );

        dto.setApprovedByName(
                document.getApprovedBy() != null
                        ? document.getApprovedBy().getFullName()
                        : null
        );

        dto.setApprovedAt(document.getApprovedAt());
        dto.setCreatedAt(document.getCreatedAt());
        dto.setDescription(document.getDescription());

        dto.setChunkCount(
                document.getChunks() != null
                        ? (long) document.getChunks().size()
                        : 0L
        );

        return dto;
    }

    // 1. Lấy danh sách tất cả tài liệu
    @Transactional(readOnly = true)
    public List<AIKnowledgeDocumentDTO> getAllDocuments() {

        return documentRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // 2. Lấy danh sách tài liệu theo trạng thái
    @Transactional(readOnly = true)
    public List<AIKnowledgeDocumentDTO> getDocumentsByStatus(
            AIKnowledgeStatus status
    ) {

        return documentRepository.findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // 3. Lấy chi tiết tài liệu
    @Transactional(readOnly = true)
    public AIKnowledgeDocumentDTO getDocument(Long documentId) {

        AIKnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài liệu: " + documentId
                ));

        return toDTO(document);
    }

    // 4. Admin duyệt tài liệu và bắt đầu xử lý
    public AIKnowledgeDocumentDTO approveDocument(
            Long documentId,
            User admin
    ) {

        AIKnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài liệu: " + documentId
                ));

        if (document.getStatus() != AIKnowledgeStatus.PENDING) {
            throw new IllegalStateException(
                    "Chỉ có thể duyệt tài liệu đang ở trạng thái PENDING"
            );
        }

        // 1. Chuyển trạng thái sang PROCESSING
        document.setStatus(AIKnowledgeStatus.PROCESSING);

        documentRepository.save(document);

        // 2. Xử lý trích xuất, chunking, embedding và indexing
        processingService.processDocument(documentId);

        // 3. Lấy lại dữ liệu sau khi xử lý
        AIKnowledgeDocument processedDocument =
                documentRepository.findById(documentId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Không tìm thấy tài liệu: " + documentId
                        ));

        // 4. Chỉ ghi nhận người duyệt nếu xử lý thành công
        if (processedDocument.getStatus() == AIKnowledgeStatus.APPROVED) {

            processedDocument.setApprovedBy(admin);
            processedDocument.setApprovedAt(LocalDateTime.now());

            documentRepository.save(processedDocument);
        }

        return toDTO(processedDocument);
    }

    // 5. Admin từ chối tài liệu
    @Transactional
    public AIKnowledgeDocumentDTO rejectDocument(
            Long documentId,
            User admin
    ) {

        AIKnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài liệu: " + documentId
                ));

        if (document.getStatus() != AIKnowledgeStatus.PENDING) {
            throw new IllegalStateException(
                    "Chỉ có thể từ chối tài liệu đang ở trạng thái PENDING"
            );
        }

        document.setStatus(AIKnowledgeStatus.REJECTED);

        AIKnowledgeDocument savedDocument =
                documentRepository.save(document);

        return toDTO(savedDocument);
    }


    @Transactional
    public AIKnowledgeDocumentDTO uploadDocument(
            org.springframework.web.multipart.MultipartFile file,
            AIKnowledgeDocumentUploadRequest request,
            User uploader
    ) {

        // 1. Kiểm tra file
        aiCloudinaryService.validate(file);

        // 2. Upload lên Cloudinary AI
        AICloudinaryService.UploadedAIFile uploadedFile =
                aiCloudinaryService.upload(file);

        try {
            // 3. Lưu metadata vào MySQL
            AIKnowledgeDocument document = new AIKnowledgeDocument();

            document.setTitle(request.getTitle().trim());
            document.setFileName(file.getOriginalFilename());
            document.setFileUrl(uploadedFile.url());
            document.setPublicId(uploadedFile.publicId());
            document.setFileType(uploadedFile.format().toUpperCase());
            document.setCategory(request.getCategory().trim());
            document.setDescription(request.getDescription());
            document.setVersion(1);
            document.setStatus(AIKnowledgeStatus.PENDING);
            document.setUploadedBy(uploader);

            AIKnowledgeDocument savedDocument =
                    documentRepository.save(document);

            return toDTO(savedDocument);

        } catch (Exception e) {

            // Nếu lưu MySQL thất bại, xóa file vừa upload
            aiCloudinaryService.delete(uploadedFile.publicId(), uploadedFile.resourceType()
            );

            throw new IllegalStateException(
                    "Không thể lưu thông tin tài liệu", e
            );
        }
    }

    // 6. Admin lưu trữ tài liệu
    @Transactional
    public AIKnowledgeDocumentDTO archiveDocument(Long documentId) {

        AIKnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài liệu: " + documentId
                ));

        if (document.getStatus() != AIKnowledgeStatus.APPROVED) {
            throw new IllegalStateException(
                    "Chỉ có thể lưu trữ tài liệu đã được duyệt"
            );
        }

        // Chuyển trạng thái sang ARCHIVED
        document.setStatus(AIKnowledgeStatus.ARCHIVED);

        AIKnowledgeDocument savedDocument =
                documentRepository.save(document);

        return toDTO(savedDocument);
    }

}
