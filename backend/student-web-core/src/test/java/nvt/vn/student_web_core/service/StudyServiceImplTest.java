package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.handler.ResourceNotFoundException;
import nvt.vn.student_web_core.model.Department;
import nvt.vn.student_web_core.model.FileAttachment;
import nvt.vn.student_web_core.model.ResourceType;
import nvt.vn.student_web_core.model.Staff;
import nvt.vn.student_web_core.model.StudyResource;
import nvt.vn.student_web_core.model.ViewStatus;
import nvt.vn.student_web_core.payload.student.ResourceSearchResponse;
import nvt.vn.student_web_core.payload.student.StudyResourceDetailResponse;
import nvt.vn.student_web_core.payload.student.StudyResourceSummaryResponse;
import nvt.vn.student_web_core.repository.DepartmentRepo;
import nvt.vn.student_web_core.repository.StudyResourceRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("StudyServiceImpl - goc hoc tap: tai lieu moi, tra cuu theo khoa, chi tiet tai lieu")
class StudyServiceImplTest {

    @Mock
    private StudyResourceRepo studyResourceRepo;
    @Mock
    private DepartmentRepo departmentRepo;

    @InjectMocks
    private StudyServiceImpl service;

    private Department department;
    private Staff staff;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Cong nghe thong tin");
        staff = new Staff();
        staff.setUserId("st001");
        staff.setDepartment(department);
    }

    private StudyResource resource(int id, String title, ViewStatus status, LocalDateTime createAt) {
        StudyResource r = new StudyResource();
        r.setResourceId(id);
        r.setTitle(title);
        r.setDescription("Mo ta " + id);
        r.setStatus(status);
        r.setCreateAt(createAt);
        r.setResourceType(ResourceType.DOCUMENT);
        r.setStaff(staff);
        return r;
    }

    private static FileAttachment file(String id) {
        FileAttachment f = new FileAttachment();
        f.setFileId(id);
        f.setFileName(id + ".pdf");
        f.setFileType("application/pdf");
        f.setFileSize(2048);
        f.setFileUrl("http://cdn/" + id + ".pdf");
        return f;
    }


    @Test
    @DisplayName("getHotResources: lay theo limit, chi VISIBLE, moi nhat truoc, map day du ke ca resourceId va isNew")
    void hotResources_mapsVisible() {
        StudyResource r = resource(1, "De cuong", ViewStatus.VISIBLE, LocalDateTime.now().minusDays(1));
        r.getFiles().add(file("f1"));
        when(studyResourceRepo.findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), any(Pageable.class)))
                .thenReturn(List.of(r));
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);

        List<StudyResourceSummaryResponse> result = service.getHotResources(6);

        verify(studyResourceRepo).findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), pageable.capture());
        assertEquals(6, pageable.getValue().getPageSize());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(1, result.size());
        StudyResourceSummaryResponse s = result.get(0);
        assertEquals(1, s.getResourceId());
        assertTrue(s.isNew());
        assertEquals("De cuong", s.getTitle());
        assertEquals("Mo ta 1", s.getDescription());
        assertEquals("CNTT", s.getDepartmentId());
        assertEquals("Cong nghe thong tin", s.getDepartmentName());
        assertEquals(1, s.getFiles().size());
        assertEquals("f1.pdf", s.getFiles().get(0).getFileName());
        assertEquals(2048, s.getFiles().get(0).getFileSize());
        assertEquals("http://cdn/f1.pdf", s.getFiles().get(0).getFileUrl());
    }

    @Test
    @DisplayName("getHotResources: tai lieu cu hon 7 ngay khong co co isNew")
    void hotResources_oldIsNotNew() {
        StudyResource old = resource(3, "Cu", ViewStatus.VISIBLE, LocalDateTime.now().minusDays(30));
        when(studyResourceRepo.findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), any(Pageable.class)))
                .thenReturn(List.of(old));

        assertFalse(service.getHotResources(6).get(0).isNew());
    }

    @Test
    @DisplayName("getHotResources: truy van chi lay VISIBLE nen danh sach khong co phan tu null")
    void hotResources_noNullItems() {
        StudyResource visible = resource(1, "Hien thi", ViewStatus.VISIBLE, LocalDateTime.now());
        when(studyResourceRepo.findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), any(Pageable.class)))
                .thenReturn(List.of(visible));

        List<StudyResourceSummaryResponse> result = service.getHotResources(10);

        assertTrue(result.stream().allMatch(Objects::nonNull));
        assertEquals("Hien thi", result.get(0).getTitle());
    }

    @Test
    @DisplayName("getHotResources: limit null / <= 0 -> dung mac dinh 10; limit qua lon -> toi da 50")
    void hotResources_limitClamped() {
        when(studyResourceRepo.findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), any(Pageable.class)))
                .thenReturn(List.of());
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);

        service.getHotResources(null);
        service.getHotResources(0);
        service.getHotResources(1000);

        verify(studyResourceRepo, times(3)).findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), pageable.capture());
        assertEquals(List.of(10, 10, 50), pageable.getAllValues().stream().map(Pageable::getPageSize).toList());
    }

    @Test
    @DisplayName("getHotResources: chua co tai lieu -> danh sach rong")
    void hotResources_empty() {
        when(studyResourceRepo.findByStatusOrderByCreateAtDesc(eq(ViewStatus.VISIBLE), any(Pageable.class)))
                .thenReturn(List.of());
        assertTrue(service.getHotResources(10).isEmpty());
    }


    @Test
    @DisplayName("Tra cuu: thieu loai tai lieu -> 400; khoa khong ton tai -> 404")
    void lookup_validation() {
        ResponseStatusException noType = assertThrows(ResponseStatusException.class,
                () -> service.lookupResourceByDepartment("CNTT", null, "", 0));
        assertEquals(400, noType.getStatusCode().value());

        when(departmentRepo.existsById("XXX")).thenReturn(false);
        ResponseStatusException noDept = assertThrows(ResponseStatusException.class,
                () -> service.lookupResourceByDepartment("XXX", ResourceType.EXAM, "", 0));
        assertEquals(404, noDept.getStatusCode().value());
        verify(studyResourceRepo, never()).search(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Tra cuu thanh cong: chi tai lieu HIEN THI, tu khoa duoc trim, nam > 0 thanh bo loc, tra ve cac nam co san")
    void lookup_success() {
        LocalDateTime now = LocalDateTime.now();
        StudyResource recent = resource(1, "Moi", ViewStatus.VISIBLE, now.minusDays(1));
        recent.getFiles().add(file("f1"));
        StudyResource old = resource(2, "Cu", ViewStatus.VISIBLE, now.minusDays(30));
        StudyResource noDate = resource(3, "Khong ngay", ViewStatus.VISIBLE, null);
        noDate.setFiles(null);
        when(departmentRepo.existsById("CNTT")).thenReturn(true);
        when(studyResourceRepo.search(any(), any(), any(), any(), any())).thenReturn(List.<Object>of(recent, old, noDate));
        when(studyResourceRepo.findYears(ViewStatus.VISIBLE, "CNTT", ResourceType.DOCUMENT)).thenReturn(List.of(2026, 2025));
        ArgumentCaptor<Integer> year = ArgumentCaptor.forClass(Integer.class);

        ResourceSearchResponse res = service.lookupResourceByDepartment("CNTT", ResourceType.DOCUMENT, "  giai tich ", 2026);

        verify(studyResourceRepo).search(eq(ViewStatus.VISIBLE), eq("CNTT"), eq(ResourceType.DOCUMENT), eq("giai tich"), year.capture());
        assertEquals(2026, year.getValue());
        assertEquals(List.of(2026, 2025), res.getAvailableYears());
        assertEquals(3, res.getItems().size());

        StudyResourceSummaryResponse first = res.getItems().get(0);
        assertEquals(1, first.getResourceId());
        assertEquals("CNTT", first.getDepartmentId());
        assertTrue(first.isNew());
        assertEquals(1, first.getFiles().size());
        assertFalse(res.getItems().get(1).isNew());
        assertFalse(res.getItems().get(2).isNew());
        assertTrue(res.getItems().get(2).getFiles().isEmpty());
    }

    @Test
    @DisplayName("Tra cuu khong tu khoa va nam 0 -> kw rong, khong loc nam")
    void lookup_noFilters() {
        when(departmentRepo.existsById("CNTT")).thenReturn(true);
        when(studyResourceRepo.search(any(), any(), any(), any(), any())).thenReturn(List.<Object>of());
        when(studyResourceRepo.findYears(any(), any(), any())).thenReturn(List.of());
        ArgumentCaptor<Integer> year = ArgumentCaptor.forClass(Integer.class);

        ResourceSearchResponse res = service.lookupResourceByDepartment("CNTT", ResourceType.EXAM, null, 0);

        verify(studyResourceRepo).search(eq(ViewStatus.VISIBLE), eq("CNTT"), eq(ResourceType.EXAM), eq(""), year.capture());
        assertNull(year.getValue());
        assertTrue(res.getItems().isEmpty());
        assertTrue(res.getAvailableYears().isEmpty());
    }

    @Test
    @DisplayName("Nam am cung xem nhu khong loc")
    void lookup_negativeYear() {
        when(departmentRepo.existsById("CNTT")).thenReturn(true);
        when(studyResourceRepo.search(any(), any(), any(), any(), any())).thenReturn(List.<Object>of());
        ArgumentCaptor<Integer> year = ArgumentCaptor.forClass(Integer.class);

        service.lookupResourceByDepartment("CNTT", ResourceType.EXAM, "", -5);

        verify(studyResourceRepo).search(any(), any(), any(), any(), year.capture());
        assertNull(year.getValue());
    }


    @Test
    @DisplayName("Chi tiet tai lieu: day du thong tin, khoa va cac tep")
    void detail_success() {
        StudyResource r = resource(5, "Chi tiet", ViewStatus.VISIBLE, LocalDateTime.of(2026, 3, 1, 9, 0));
        r.getFiles().add(file("a"));
        r.getFiles().add(file("b"));
        when(studyResourceRepo.findById(5)).thenReturn(Optional.of(r));

        StudyResourceDetailResponse res = service.getResourceDetail(5);

        assertEquals(5, res.getResourceId());
        assertEquals("Chi tiet", res.getTitle());
        assertEquals("Mo ta 5", res.getDescription());
        assertEquals(LocalDateTime.of(2026, 3, 1, 9, 0), res.getCreateAt());
        assertEquals("CNTT", res.getDepartmentId());
        assertEquals("Cong nghe thong tin", res.getDepartmentName());
        assertEquals(List.of("a.pdf", "b.pdf"), res.getFiles().stream().map(f -> f.getFileName()).toList());
        assertFalse(res.isNew());
    }

    @Test
    @DisplayName("Chi tiet tai lieu: tai lieu moi dang (<= 7 ngay) co isNew va co ten nguoi dang")
    void detail_newAndAuthor() {
        staff.setFullName("Nguyen Van A");
        StudyResource r = resource(7, "Moi", ViewStatus.VISIBLE, LocalDateTime.now().minusDays(2));
        when(studyResourceRepo.findById(7)).thenReturn(Optional.of(r));

        StudyResourceDetailResponse res = service.getResourceDetail(7);

        assertTrue(res.isNew());
        assertEquals("Nguyen Van A", res.getAuthorName());
    }

    @Test
    @DisplayName("Tai lieu khong ton tai hoac bi an -> ResourceNotFoundException")
    void detail_notFoundOrHidden() {
        when(studyResourceRepo.findById(9)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getResourceDetail(9));

        StudyResource hidden = resource(6, "An", ViewStatus.HIDDEN, LocalDateTime.now());
        when(studyResourceRepo.findById(6)).thenReturn(Optional.of(hidden));
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> service.getResourceDetail(6));
        assertEquals("Tài liệu không tồn tại", ex.getMessage());
    }
}
