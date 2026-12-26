package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.DocumentRequest;
import nvt.vn.student_web_core.payload.DocumentResponse;
import nvt.vn.student_web_core.payload.StaffPageResponse;
import nvt.vn.student_web_core.repository.DepartmentRepo;
import nvt.vn.student_web_core.repository.DocumentRelationRepo;
import nvt.vn.student_web_core.repository.DocumentRepo;
import nvt.vn.student_web_core.util.AuthUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepo documentRepo;

    @Mock
    private DocumentRelationRepo relationRepo;

    @Mock
    private DepartmentRepo departmentRepo;

    @Mock
    private AuthUtil authUtil;

    @Mock
    private CloudinaryService cloudinaryService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private DocumentService documentService;

    private Department deptIT;
    private Department deptOther;
    private Staff staff;

    @BeforeEach
    void setUp() {
        deptIT = new Department();
        deptIT.setDepartmentId("CNTT");
        deptIT.setName("Khoa Công nghệ Thông tin");

        deptOther = new Department();
        deptOther.setDepartmentId("DT");
        deptOther.setName("Phòng Đào tạo");

        staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nguyen Van Staff");
        staff.setDepartment(deptIT);

        lenient().when(authUtil.loggedInUser()).thenReturn(staff);
    }

    @Test
    void staffPage_usesOneBasedPageAndAppliesFilters() {
        when(documentRepo.findStaffPage(eq("CNTT"), eq("decree"), eq(ViewStatus.HIDDEN),
                eq(ValidityStatus.EXPIRED), any(Pageable.class)))
                .thenAnswer(invocation -> Page.empty(invocation.getArgument(4)));

        StaffPageResponse<DocumentResponse> response =
                documentService.staffPage(" decree ", "HIDDEN", "EXPIRED", 2, 25);

        org.mockito.ArgumentCaptor<Pageable> pageable = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(documentRepo).findStaffPage(eq("CNTT"), eq("decree"), eq(ViewStatus.HIDDEN),
                eq(ValidityStatus.EXPIRED), pageable.capture());
        assertEquals(1, pageable.getValue().getPageNumber());
        assertEquals(10, pageable.getValue().getPageSize());
        assertEquals("createAt", pageable.getValue().getSort().getOrderFor("createAt").getProperty());
        assertEquals("DESC", pageable.getValue().getSort().getOrderFor("createAt").getDirection().name());
        assertEquals("docId", pageable.getValue().getSort().getOrderFor("docId").getProperty());
        assertEquals(2, response.pageNumber());
        assertEquals(10, response.pageSize());
        assertEquals(0, response.totalElements());
    }

    @Test
    void testCreateDocument_withValidityPending_success() {
        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Quyết định 1", "Nội dung 1", "PENDING", null, List.of()
        );

        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(invocation -> {
            Document d = invocation.getArgument(0);
            d.setDocId(1);
            return d;
        });
        when(relationRepo.findIncoming(anyCollection())).thenReturn(List.of());

        DocumentResponse resp = documentService.create(req, null);

        assertNotNull(resp);
        assertEquals("PENDING", resp.validity());
        assertEquals("PENDING", resp.selectedValidity());
        assertEquals("01/QĐ-CNTT", resp.docNumber());
    }

    @Test
    void testCreateDocument_linkToItself_throwsException() {
        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Quyết định 1", "Nội dung 1", "IN_EFFECT", null,
                List.of(new DocumentRequest.RelationRequest(1, "REPLACES"))
        );

        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(invocation -> {
            Document d = invocation.getArgument(0);
            d.setDocId(1);
            return d;
        });

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            documentService.create(req, null);
        });

        assertNotNull(ex);
    }

    @Test
    void testCreateDocument_duplicateRelationInRequest_throwsException() {
        Document doc2 = new Document();
        doc2.setDocId(2);
        doc2.setDocNumber("02/QĐ-CNTT");
        doc2.setDepartment(deptIT);

        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Quyết định 1", "Nội dung 1", "IN_EFFECT", null,
                List.of(
                        new DocumentRequest.RelationRequest(2, "REPLACES"),
                        new DocumentRequest.RelationRequest(2, "AMENDS")
                )
        );

        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(invocation -> {
            Document d = invocation.getArgument(0);
            d.setDocId(1);
            return d;
        });
        when(documentRepo.findById(2)).thenReturn(Optional.of(doc2));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            documentService.create(req, null);
        });

        assertNotNull(ex);
    }

    @Test
    void testCreateDocument_linkToDifferentDepartment_throwsException() {
        Document docOther = new Document();
        docOther.setDocId(3);
        docOther.setDocNumber("03/QĐ-DT");
        docOther.setDepartment(deptOther);

        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Quyết định 1", "Nội dung 1", "IN_EFFECT", null,
                List.of(new DocumentRequest.RelationRequest(3, "REPLACES"))
        );

        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(invocation -> {
            Document d = invocation.getArgument(0);
            d.setDocId(1);
            return d;
        });
        when(documentRepo.findById(3)).thenReturn(Optional.of(docOther));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            documentService.create(req, null);
        });

        assertNotNull(ex);
    }

    @Test
    void testCreateDocument_whenReverseRelationAlreadyExists_throwsException() {
        Document doc2 = new Document();
        doc2.setDocId(2);
        doc2.setDocNumber("02/QĐ-CNTT");
        doc2.setDepartment(deptIT);

        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Quyết định 1", "Nội dung 1", "IN_EFFECT", null,
                List.of(new DocumentRequest.RelationRequest(2, "AMENDS"))
        );

        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(invocation -> {
            Document d = invocation.getArgument(0);
            d.setDocId(1);
            return d;
        });
        when(documentRepo.findById(2)).thenReturn(Optional.of(doc2));
        // doc2 already points to doc1
        when(relationRepo.findByDocumentIdAndRelatedDocumentId(2, 1))
                .thenReturn(Optional.of(new DocumentRelation()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            documentService.create(req, null);
        });

        assertNotNull(ex);
    }

    @Test
    void testCreateDocument_replacesRelation_automaticallyMarksReplacedAsExpired() {
        Document doc2 = new Document();
        doc2.setDocId(2);
        doc2.setDocNumber("02/QĐ-CNTT");
        doc2.setTitle("Văn bản cũ");
        doc2.setDepartment(deptIT);
        doc2.setValidity(ValidityStatus.IN_EFFECT);

        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Quyết định thay thế", "Nội dung mới", "IN_EFFECT", null,
                List.of(new DocumentRequest.RelationRequest(2, "REPLACES"))
        );

        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(invocation -> {
            Document d = invocation.getArgument(0);
            if (d.getDocId() == null) d.setDocId(1);
            return d;
        });
        when(documentRepo.findById(2)).thenReturn(Optional.of(doc2));
        when(relationRepo.findByDocumentIdAndRelatedDocumentId(2, 1)).thenReturn(Optional.empty());
        when(relationRepo.findIncoming(anyCollection())).thenReturn(List.of());

        DocumentResponse resp = documentService.create(req, null);

        assertNotNull(resp);
        // doc2 must be updated to EXPIRED
        assertEquals(ValidityStatus.EXPIRED, doc2.getValidity());
        verify(documentRepo).save(doc2);
    }

    @Test
    void testToResponse_displaysDirectAndInverseRelationsAndAutoExpiresReplaced() {
        // doc1: created by staff, was replaced by doc2 (incoming relation)
        Document doc1 = new Document();
        doc1.setDocId(1);
        doc1.setDocNumber("01/QĐ-CNTT");
        doc1.setTitle("Văn bản số 1");
        doc1.setContent("Nội dung");
        doc1.setValidity(ValidityStatus.IN_EFFECT); // Staff originally set IN_EFFECT
        doc1.setStatus(ViewStatus.VISIBLE);
        doc1.setDepartment(deptIT);
        doc1.setStaff(staff);
        doc1.setCreateAt(LocalDateTime.now());
        doc1.setUpdateAt(LocalDateTime.now());

        // doc3: doc1 supplements doc3 (direct relation)
        Document doc3 = new Document();
        doc3.setDocId(3);
        doc3.setDocNumber("03/QĐ-CNTT");
        doc3.setTitle("Văn bản số 3");

        DocumentRelation directRel = new DocumentRelation();
        directRel.setRelationId(101);
        directRel.setDocument(doc1);
        directRel.setRelatedDocument(doc3);
        directRel.setRelationType(DocumentRelationType.SUPPLEMENTS);
        doc1.setRelatedDocuments(new ArrayList<>(List.of(directRel)));

        // doc2 replaces doc1 (incoming relation)
        Document doc2 = new Document();
        doc2.setDocId(2);
        doc2.setDocNumber("02/QĐ-CNTT");
        doc2.setTitle("Văn bản số 2 thay thế số 1");

        DocumentRelation incomingRel = new DocumentRelation();
        incomingRel.setRelationId(102);
        incomingRel.setDocument(doc2);
        incomingRel.setRelatedDocument(doc1);
        incomingRel.setRelationType(DocumentRelationType.REPLACES);

        when(documentRepo.findById(1)).thenReturn(Optional.of(doc1));
        when(relationRepo.findIncoming(List.of(1))).thenReturn(List.of(incomingRel));

        DocumentResponse resp = documentService.staffDetail(1);

        assertNotNull(resp);
        // Effective validity must be EXPIRED because it is replaced by doc2
        assertEquals("EXPIRED", resp.validity());
        assertEquals("IN_EFFECT", resp.selectedValidity());

        // Must contain both direct relation (SUPPLEMENTS) and reverse relation (REPLACED_BY)
        assertEquals(2, resp.relations().size());

        DocumentResponse.Relation direct = resp.relations().stream()
                .filter(r -> !r.incoming()).findFirst().orElseThrow();
        assertEquals(3, direct.docId());
        assertEquals("SUPPLEMENTS", direct.type());

        DocumentResponse.Relation reverse = resp.relations().stream()
                .filter(DocumentResponse.Relation::incoming).findFirst().orElseThrow();
        assertEquals(2, reverse.docId());
        assertEquals("REPLACED_BY", reverse.type());
    }

    @Test
    void testUpdateDocument_whenReplacedByAnother_locksValidityToExpired() {
        Document doc1 = new Document();
        doc1.setDocId(1);
        doc1.setDocNumber("01/QĐ-CNTT");
        doc1.setTitle("Văn bản số 1");
        doc1.setContent("Nội dung");
        doc1.setValidity(ValidityStatus.EXPIRED);
        doc1.setStatus(ViewStatus.VISIBLE);
        doc1.setDepartment(deptIT);
        doc1.setStaff(staff);
        doc1.setCreateAt(LocalDateTime.now());
        doc1.setUpdateAt(LocalDateTime.now());

        Document doc2 = new Document();
        doc2.setDocId(2);
        doc2.setDocNumber("02/QĐ-CNTT");
        doc2.setTitle("Văn bản thay thế");

        // incoming relation from doc2: REPLACES
        DocumentRelation incomingRel = new DocumentRelation();
        incomingRel.setDocument(doc2);
        incomingRel.setRelatedDocument(doc1);
        incomingRel.setRelationType(DocumentRelationType.REPLACES);

        when(documentRepo.findById(1)).thenReturn(Optional.of(doc1));
        when(documentRepo.existsByDocNumberIgnoreCaseAndDocIdNot("01/QĐ-CNTT", 1)).thenReturn(false);
        when(relationRepo.findIncoming(List.of(1))).thenReturn(List.of(incomingRel));
        when(documentRepo.save(any(Document.class))).thenAnswer(i -> i.getArgument(0));

        // Staff tries to set validity back to "IN_EFFECT"
        DocumentRequest req = new DocumentRequest(
                "01/QĐ-CNTT", "Văn bản số 1 đã sửa", "Nội dung mới", "IN_EFFECT", null, List.of()
        );

        DocumentResponse resp = documentService.update(1, req, null);

        assertNotNull(resp);
        // doc1 validity is locked to EXPIRED
        assertEquals(ValidityStatus.EXPIRED, doc1.getValidity());
        assertEquals("EXPIRED", resp.validity());
    }

    @Test
    void testDepartments_whenNotLoggedIn_throwsLoginRequiredWithoutReadingDepartments() {
        when(authUtil.loggedInUser()).thenReturn(null);

        SecurityException ex = assertThrows(SecurityException.class,
                () -> documentService.departments());

        assertEquals("Vui lòng đăng nhập để thực hiện chức năng này", ex.getMessage());
        verify(departmentRepo, never()).findAll();
    }

    @Test
    void testDepartments_whenLoggedInStudent_mapsNamesAndReplacesNullNameWithEmpty() {
        when(authUtil.loggedInUser()).thenReturn(new Student());
        Department unnamed = new Department();
        unnamed.setDepartmentId("KHAC");
        unnamed.setName(null);
        when(departmentRepo.findAll()).thenReturn(List.of(deptIT, unnamed));

        List<java.util.Map<String, String>> result = documentService.departments();

        assertEquals(2, result.size());
        assertEquals("CNTT", result.get(0).get("departmentId"));
        assertEquals("", result.get(1).get("name"));
    }

    @Test
    void testStudentList_whenTitleBlank_usesListByDepartmentAndStatus() {
        when(authUtil.loggedInUser()).thenReturn(new Student());
        when(documentRepo.findAllByDepartmentAndStatus("CNTT", ViewStatus.VISIBLE)).thenReturn(List.of());

        List<DocumentResponse> result = documentService.studentList("CNTT", "   ");

        assertTrue(result.isEmpty());
        verify(documentRepo).findAllByDepartmentAndStatus("CNTT", ViewStatus.VISIBLE);
        verify(documentRepo, never()).searchByDepartmentAndStatus(anyString(), any(), anyString());
    }

    @Test
    void testStudentList_whenTitleProvided_trimsTitleBeforeSearching() {
        when(authUtil.loggedInUser()).thenReturn(new Student());
        when(documentRepo.searchByDepartmentAndStatus("CNTT", ViewStatus.VISIBLE, "quyết định"))
                .thenReturn(List.of());

        List<DocumentResponse> result = documentService.studentList("CNTT", "  quyết định  ");

        assertTrue(result.isEmpty());
        verify(documentRepo).searchByDepartmentAndStatus("CNTT", ViewStatus.VISIBLE, "quyết định");
        verify(documentRepo, never()).findAllByDepartmentAndStatus(anyString(), any());
    }

    @Test
    void testStudentDetail_whenDocumentHidden_throwsDocumentNotFoundWithoutReturningData() {
        when(authUtil.loggedInUser()).thenReturn(new Student());
        Document hidden = new Document();
        hidden.setDocId(1);
        hidden.setStatus(ViewStatus.HIDDEN);
        when(documentRepo.findById(1)).thenReturn(Optional.of(hidden));

        NoSuchElementException ex = assertThrows(NoSuchElementException.class,
                () -> documentService.studentDetail(1));

        assertEquals("Văn bản không tồn tại", ex.getMessage());
        verify(relationRepo, never()).findIncoming(anyCollection());
    }

    @Test
    void testStaffList_whenStaffHasNoDepartment_throwsStateExceptionWithoutRepositoryCall() {
        Staff unassigned = new Staff();
        unassigned.setUserId("staff2");
        unassigned.setDepartment(null);
        when(authUtil.loggedInUser()).thenReturn(unassigned);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> documentService.staffList(null));

        assertEquals("Nhân viên chưa được gán đơn vị phụ trách", ex.getMessage());
        verify(documentRepo, never()).findAllByDepartment(anyString());
    }

    @Test
    void testCreateDocument_whenRequiredFieldIsBlank_throwsValidationExceptionWithoutWrites() {
        DocumentRequest req = new DocumentRequest("Số hiệu", "", "Nội dung", null, null, List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.create(req, null));

        assertEquals("Vui lòng điền đầy đủ thông tin bắt buộc", ex.getMessage());
        verify(documentRepo, never()).existsByDocNumberIgnoreCase(anyString());
        verify(documentRepo, never()).save(any(Document.class));
        verify(notificationService, never()).send(anyString(), any(), anyString());
    }

    @Test
    void testCreateDocument_whenDocNumberDuplicate_throwsDuplicateWithoutSave() {
        DocumentRequest req = new DocumentRequest("01/QĐ-CNTT", "Tiêu đề", "Nội dung", "IN_EFFECT", null, List.of());
        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.create(req, null));

        assertEquals("Số hiệu văn bản đã tồn tại", ex.getMessage());
        verify(documentRepo, never()).save(any(Document.class));
    }

    @Test
    void testCreateDocument_whenValidityInvalid_throwsValidityException() {
        DocumentRequest req = new DocumentRequest("01/QĐ-CNTT", "Tiêu đề", "Nội dung", "UNKNOWN", null, List.of());
        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.create(req, null));

        assertEquals("Tình trạng hiệu lực không hợp lệ", ex.getMessage());
        verify(documentRepo, never()).save(any(Document.class));
    }

    @Test
    void testCreateDocument_whenRelationDocIdMissing_throwsRelationException() {
        DocumentRequest req = new DocumentRequest("01/QĐ-CNTT", "Tiêu đề", "Nội dung", "IN_EFFECT", null,
                List.of(new DocumentRequest.RelationRequest(null, "AMENDS")));
        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(i -> {
            Document d = i.getArgument(0); d.setDocId(1); return d;
        });

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.create(req, null));

        assertEquals("Văn bản liên quan không hợp lệ", ex.getMessage());
    }

    @Test
    void testCreateDocument_whenRelationTypeInvalid_throwsRelationTypeException() {
        Document related = new Document(); related.setDocId(2); related.setDepartment(deptIT);
        DocumentRequest req = new DocumentRequest("01/QĐ-CNTT", "Tiêu đề", "Nội dung", "IN_EFFECT", null,
                List.of(new DocumentRequest.RelationRequest(2, "UNKNOWN")));
        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(documentRepo.save(any(Document.class))).thenAnswer(i -> {
            Document d = i.getArgument(0); d.setDocId(1); return d;
        });
        when(documentRepo.findById(2)).thenReturn(Optional.of(related));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.create(req, null));

        assertEquals("Loại quan hệ không hợp lệ: UNKNOWN", ex.getMessage());
    }

    @Test
    void testUpdateDocument_whenKeepAttachmentIdInvalid_throwsAndDoesNotSave() {
        Document doc = new Document();
        doc.setDocId(1); doc.setDocNumber("01/QĐ-CNTT"); doc.setTitle("Cũ"); doc.setContent("Nội dung cũ");
        doc.setValidity(ValidityStatus.IN_EFFECT); doc.setStatus(ViewStatus.VISIBLE); doc.setDepartment(deptIT);
        doc.setAttachments(new ArrayList<>());
        when(documentRepo.findById(1)).thenReturn(Optional.of(doc));
        when(documentRepo.existsByDocNumberIgnoreCaseAndDocIdNot("01/QĐ-CNTT", 1)).thenReturn(false);
        DocumentRequest req = new DocumentRequest("01/QĐ-CNTT", "Mới", "Nội dung mới", "IN_EFFECT", List.of("missing"), List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.update(1, req, null));

        assertEquals("Tập tin giữ lại không hợp lệ", ex.getMessage());
        verify(documentRepo, never()).saveAndFlush(any(Document.class));
    }

    @Test
    void testUpdateDocument_whenDuplicateDocNumber_throwsDuplicateWithoutSave() {
        Document doc = new Document(); doc.setDocId(1); doc.setDepartment(deptIT);
        when(documentRepo.findById(1)).thenReturn(Optional.of(doc));
        when(documentRepo.existsByDocNumberIgnoreCaseAndDocIdNot("02/QĐ-CNTT", 1)).thenReturn(true);
        DocumentRequest req = new DocumentRequest("02/QĐ-CNTT", "Tiêu đề", "Nội dung", "IN_EFFECT", null, List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> documentService.update(1, req, null));

        assertEquals("Số hiệu văn bản đã tồn tại", ex.getMessage());
        verify(documentRepo, never()).saveAndFlush(any(Document.class));
    }

    @Test
    void testStaffDetail_whenDocumentBelongsToAnotherDepartment_throwsForbidden() {
        Document doc = new Document(); doc.setDocId(1); doc.setDepartment(deptOther);
        when(documentRepo.findById(1)).thenReturn(Optional.of(doc));

        SecurityException ex = assertThrows(SecurityException.class,
                () -> documentService.staffDetail(1));

        assertEquals("Bạn không có quyền thao tác văn bản này", ex.getMessage());
        verify(relationRepo, never()).findIncoming(anyCollection());
    }

    @Test
    void testStaffDetail_whenNotLoggedIn_throwsLoginSecurityException() {
        when(authUtil.loggedInUser()).thenReturn(null);

        SecurityException ex = assertThrows(SecurityException.class,
                () -> documentService.staffDetail(1));

        assertEquals("Chỉ nhân viên mới được thực hiện chức năng này", ex.getMessage());
        verify(documentRepo, never()).findById(anyInt());
    }

    @Test
    void testStaffList_whenTitleProvided_trimsTitleBeforeSearch() {
        when(documentRepo.searchByDepartment("CNTT", "quyết định")).thenReturn(List.of());

        List<DocumentResponse> result = documentService.staffList("  quyết định  ");

        assertTrue(result.isEmpty());
        verify(documentRepo).searchByDepartment("CNTT", "quyết định");
        verify(documentRepo, never()).findAllByDepartment(anyString());
    }

    @Test
    void testSetVisibility_updatesStatusAndTimestamp() {
        Document doc = new Document();
        doc.setDocId(1); doc.setDocNumber("01/QĐ-CNTT"); doc.setTitle("Tiêu đề"); doc.setContent("Nội dung");
        doc.setValidity(ValidityStatus.IN_EFFECT); doc.setStatus(ViewStatus.VISIBLE); doc.setDepartment(deptIT);
        doc.setStaff(staff); doc.setAttachments(new ArrayList<>()); doc.setRelatedDocuments(new ArrayList<>());
        when(documentRepo.findById(1)).thenReturn(Optional.of(doc));
        when(documentRepo.save(doc)).thenReturn(doc);

        DocumentResponse result = documentService.setVisibility(1, ViewStatus.HIDDEN);

        assertEquals(ViewStatus.HIDDEN, doc.getStatus());
        assertEquals("HIDDEN", result.status());
        assertNotNull(doc.getUpdateAt());
    }

    @Test
    void testCreateDocument_withAttachment_uploadsAndIncludesNotification() {
        MockMultipartFile file = new MockMultipartFile("file", "quyet-dinh.pdf", "application/pdf", "pdf".getBytes());
        DocumentRequest req = new DocumentRequest("01/QĐ-CNTT", "Quyết định", "Nội dung", "IN_EFFECT", null, List.of());
        when(documentRepo.existsByDocNumberIgnoreCase("01/QĐ-CNTT")).thenReturn(false);
        when(cloudinaryService.upload(file, "attachments"))
                .thenReturn(new CloudinaryService.UploadedFile("public-1", "https://cdn/quyet-dinh.pdf", "raw", "pdf", 4));
        when(documentRepo.save(any(Document.class))).thenAnswer(i -> {
            Document d = i.getArgument(0); d.setDocId(1); return d;
        });

        DocumentResponse result = documentService.create(req, List.of(file));

        assertEquals("Quyết định", result.title());
        assertEquals(1, result.attachments().size());
        verify(notificationService).send(eq("staff1"), eq(NotificationType.NEW_DOCUMENT), contains("Quyết định"));
    }

}