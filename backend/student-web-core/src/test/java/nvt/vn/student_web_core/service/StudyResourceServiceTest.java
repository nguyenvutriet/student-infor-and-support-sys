package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.StaffPageResponse;
import nvt.vn.student_web_core.payload.staff.StudyResourceRequest;
import nvt.vn.student_web_core.payload.StudyResourceResponse;
import nvt.vn.student_web_core.repository.StudyResourceRepo;
import nvt.vn.student_web_core.util.AuthUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyResourceServiceTest {

    @Mock private StudyResourceRepo resourceRepo;
    @Mock private AuthUtil authUtil;
    @Mock private CloudinaryService cloudinaryService;
    @InjectMocks private StudyResourceService service;

    private Staff staff;

    @BeforeEach
    void setUp() {
        staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nguyen Van Staff");
        lenient().when(authUtil.loggedInUser()).thenReturn(staff);
    }

    @Test
    void page_usesOneBasedPageAndAppliesFilters() {
        when(resourceRepo.findStaffPage(eq("staff1"), eq("exam"), eq(ResourceType.EXAM),
                eq(ViewStatus.HIDDEN), any(Pageable.class)))
                .thenAnswer(invocation -> Page.empty(invocation.getArgument(4)));

        StaffPageResponse<StudyResourceResponse> response =
                service.page(" exam ", "EXAM", "HIDDEN", 2, 25);

        org.mockito.ArgumentCaptor<Pageable> pageable = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(resourceRepo).findStaffPage(eq("staff1"), eq("exam"), eq(ResourceType.EXAM),
                eq(ViewStatus.HIDDEN), pageable.capture());
        assertEquals(1, pageable.getValue().getPageNumber());
        assertEquals(10, pageable.getValue().getPageSize());
        assertEquals("DESC", pageable.getValue().getSort().getOrderFor("createAt").getDirection().name());
        assertEquals("resourceId", pageable.getValue().getSort().getOrderFor("resourceId").getProperty());
        assertEquals(2, response.pageNumber());
        assertEquals(10, response.pageSize());
        assertEquals(0, response.totalElements());
    }

    @Test
    void testCreate_whenUserIsNotStaff_throwsForbiddenWithoutSave() {
        when(authUtil.loggedInUser()).thenReturn(new Student());
        StudyResourceRequest req = new StudyResourceRequest("Đề thi", null, "EXAM", null);

        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "a.pdf",
                "application/pdf",
                new byte[]{1}
        );
        List<MultipartFile> files = List.of(mockFile);

        SecurityException ex = assertThrows(
                SecurityException.class,
                () -> service.create(req, files)
        );

        assertEquals("Chỉ nhân viên mới được thực hiện chức năng này", ex.getMessage());
        verify(resourceRepo, never()).save(any(StudyResource.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreateRequests")
    void testCreate_whenRequestFieldIsInvalid_throwsExactErrorWithoutSave(
            String scenario, String title, String resourceType, String expectedMessage) {
        StudyResourceRequest req = new StudyResourceRequest(title, null, resourceType, null);
        MockMultipartFile file = new MockMultipartFile(
                "file", "a.pdf", "application/pdf", new byte[]{1});

        List<MultipartFile> files = List.of(file);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create(req, files));

        assertEquals(expectedMessage, ex.getMessage());
        verify(resourceRepo, never()).save(any(StudyResource.class));
    }

    static Stream<Arguments> invalidCreateRequests() {
        return Stream.of(
                Arguments.of("title is blank", "  ", "EXAM",
                        "Vui lòng điền đầy đủ thông tin bắt buộc"),
                Arguments.of("title exceeds 255 characters", "A".repeat(256), "EXAM",
                        "Tiêu đề không được vượt quá 255 ký tự"),
                Arguments.of("resource type is blank", "Đề thi", " ",
                        "Vui lòng chọn loại tài liệu"),
                Arguments.of("resource type is invalid", "Đề thi", "UNKNOWN",
                        "Loại tài liệu không hợp lệ")
        );
    }

    @Test
    void testCreate_whenFileListIsEmpty_throwsMinimumFileErrorWithoutSave() {
        StudyResourceRequest req = new StudyResourceRequest("Đề thi", null, "EXAM", null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create(req, List.of()));

        assertEquals("Vui lòng chọn ít nhất một tập tin", ex.getMessage());
        verify(resourceRepo, never()).save(any(StudyResource.class));
    }

    @Test
    void testCreate_whenFileCountExceeds10_throwsMaximumFileErrorWithoutUpload() {
        StudyResourceRequest req = new StudyResourceRequest("Đề thi", null, "EXAM", null);
        List<MultipartFile> files = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            files.add(new MockMultipartFile("file" + i, "a.pdf", "application/pdf", new byte[]{1}));
        }

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.create(req, files));

        assertEquals("Mỗi tài liệu tối đa 10 tập tin", ex.getMessage());
        verify(cloudinaryService, never()).upload(any(), anyString());
        verify(resourceRepo, never()).save(any(StudyResource.class));
    }

    @Test
    void testCreate_withExactly255TitleAndOneFile_savesCapturedResourceAndAttachment() {
        MockMultipartFile file = new MockMultipartFile("file", "de-thi.pdf", "application/pdf", new byte[]{1, 2, 3});
        StudyResourceRequest req = new StudyResourceRequest("A".repeat(255), "  Mô tả  ", " EXAM ", null);
        when(cloudinaryService.upload(file, "study-resources")).thenReturn(
                new CloudinaryService.UploadedFile("file-1", "https://example.com/de-thi.pdf", "raw", "pdf", 3));
        when(resourceRepo.save(any(StudyResource.class))).thenAnswer(invocation -> {
            StudyResource r = invocation.getArgument(0);
            r.setResourceId(1);
            return r;
        });

        StudyResourceResponse response = service.create(req, List.of(file));

        ArgumentCaptor<StudyResource> captor = ArgumentCaptor.forClass(StudyResource.class);
        verify(resourceRepo).save(captor.capture());
        StudyResource saved = captor.getValue();
        assertEquals("A".repeat(255), saved.getTitle());
        assertEquals("Mô tả", saved.getDescription());
        assertEquals(ResourceType.EXAM, saved.getResourceType());
        assertEquals(ViewStatus.VISIBLE, saved.getStatus());
        assertEquals(1, saved.getFiles().size());
        assertEquals("file-1", saved.getFiles().getFirst().getFileId());
        assertEquals(1, response.id());
    }

    @Test
    void testDetail_whenResourceDoesNotExist_throwsDocumentNotFoundWithoutResponse() {
        when(resourceRepo.findById(404)).thenReturn(Optional.empty());

        NoSuchElementException ex = assertThrows(NoSuchElementException.class,
                () -> service.detail(404));

        assertEquals("Tài liệu không tồn tại", ex.getMessage());
    }

    @Test
    void testDetail_whenResourceBelongsToAnotherStaff_throwsPermissionWithoutResponse() {
        Staff other = new Staff();
        other.setUserId("staff2");
        StudyResource resource = new StudyResource();
        resource.setResourceId(1);
        resource.setStaff(other);
        when(resourceRepo.findById(1)).thenReturn(Optional.of(resource));

        SecurityException ex = assertThrows(SecurityException.class,
                () -> service.detail(1));

        assertEquals("Bạn không có quyền thao tác tài liệu này", ex.getMessage());
    }

    @Test
    void testUpdate_whenKeepFileIdIsUnknown_throwsInvalidAttachmentWithoutWrites() {
        StudyResource resource = new StudyResource();
        resource.setResourceId(1);
        resource.setStaff(staff);
        resource.setFiles(new ArrayList<>());
        when(resourceRepo.findById(1)).thenReturn(Optional.of(resource));
        StudyResourceRequest req = new StudyResourceRequest("Đề thi", null, "EXAM", List.of("missing"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.update(1, req, null));

        assertEquals("Tập tin giữ lại không hợp lệ", ex.getMessage());
        verify(resourceRepo, never()).save(any(StudyResource.class));
        verify(cloudinaryService, never()).delete(anyString(), anyString());
    }

    @Test
    void testDelete_whenOwnedResourceHasFiles_deletesDatabaseThenCapturedFileIds() {
        StudyResource resource = new StudyResource();
        resource.setResourceId(1);
        resource.setStaff(staff);
        FileAttachment file = new FileAttachment();
        file.setFileId("file-1");
        resource.setFiles(new ArrayList<>(List.of(file)));
        when(resourceRepo.findById(1)).thenReturn(Optional.of(resource));

        service.delete(1);

        verify(resourceRepo).delete(resource);
        verify(resourceRepo).flush();
        verify(cloudinaryService).delete("file-1", "raw");
    }

    @Test
    void testSetVisibility_whenOwnedResource_updatesCapturedStatus() {
        StudyResource resource = new StudyResource();
        resource.setResourceId(1);
        resource.setStaff(staff);
        resource.setStatus(ViewStatus.VISIBLE);
        when(resourceRepo.findById(1)).thenReturn(Optional.of(resource));
        when(resourceRepo.save(resource)).thenReturn(resource);

        StudyResourceResponse response = service.setVisibility(1, ViewStatus.HIDDEN);

        ArgumentCaptor<StudyResource> captor = ArgumentCaptor.forClass(StudyResource.class);
        verify(resourceRepo).save(captor.capture());
        assertEquals(ViewStatus.HIDDEN, captor.getValue().getStatus());
        assertEquals("HIDDEN", response.status());
    }
}
