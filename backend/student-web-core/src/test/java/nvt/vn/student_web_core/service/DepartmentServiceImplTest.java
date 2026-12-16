package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.handler.ResourceNotFoundException;
import nvt.vn.student_web_core.model.Department;
import nvt.vn.student_web_core.model.FileAttachment;
import nvt.vn.student_web_core.model.Staff;
import nvt.vn.student_web_core.model.StudyResource;
import nvt.vn.student_web_core.payload.student.DepartmentDetailResponse;
import nvt.vn.student_web_core.payload.student.DepartmentSummaryResponse;
import nvt.vn.student_web_core.repository.DepartmentRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DepartmentServiceImpl - danh sach khoa/vien va trang chi tiet cua goc hoc tap")
class DepartmentServiceImplTest {

    @Mock
    private DepartmentRepo departmentRepo;

    @InjectMocks
    private DepartmentServiceImpl service;

    private Department cntt;
    private Staff head;

    @BeforeEach
    void setUp() {
        cntt = new Department();
        cntt.setDepartmentId("CNTT");
        cntt.setName("Cong nghe thong tin");
        cntt.setDescription("Mo ta khoa");
        cntt.setEmail("cntt@school.edu.vn");
        cntt.setPhone("0123");
        cntt.setLocation("A1");
        cntt.setLogoUrl("http://cdn/logo.png");
        head = new Staff();
        head.setUserId("st001");
        head.setDepartment(cntt);
        when(departmentRepo.countByExam()).thenReturn(4L);
        when(departmentRepo.countByDocument()).thenReturn(9L);
    }

    private StudyResource resource(int id, LocalDateTime createAt) {
        StudyResource r = new StudyResource();
        r.setResourceId(id);
        r.setTitle("TL " + id);
        r.setDescription("Mo ta " + id);
        r.setCreateAt(createAt);
        r.setStaff(head);
        FileAttachment f = new FileAttachment();
        f.setFileId("f" + id);
        f.setFileName("f" + id + ".pdf");
        f.setFileUrl("http://cdn/f" + id);
        f.setFileType("application/pdf");
        f.setFileSize(100 + id);
        r.getFiles().add(f);
        return r;
    }

    @Test
    @DisplayName("getAllDepartment: map day du thong tin va so luong de thi/tai lieu")
    void getAll() {
        when(departmentRepo.findAll()).thenReturn(List.of(cntt));

        List<DepartmentSummaryResponse> result = service.getAllDepartment();

        assertEquals(1, result.size());
        DepartmentSummaryResponse d = result.get(0);
        assertEquals("CNTT", d.getDepartmentId());
        assertEquals("Cong nghe thong tin", d.getName());
        assertEquals("Mo ta khoa", d.getDescription());
        assertEquals("cntt@school.edu.vn", d.getEmail());
        assertEquals("0123", d.getPhone());
        assertEquals("A1", d.getLocation());
        assertEquals("http://cdn/logo.png", d.getLogoUrl());
        assertEquals(4L, d.getExamCount());
        assertEquals(9L, d.getDocumentCount());
    }

    @Test
    @DisplayName("getAllDepartment: chua co khoa nao -> danh sach rong")
    void getAll_empty() {
        when(departmentRepo.findAll()).thenReturn(List.of());
        assertTrue(service.getAllDepartment().isEmpty());
    }

    @Test
    @DisplayName("findDepartment: khong ton tai -> ResourceNotFoundException")
    void find_notFound() {
        when(departmentRepo.findById("XXX")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findDepartment("XXX"));
    }

    @Test
    @DisplayName("findDepartment: khoa chua co nguoi phu trach -> ResourceNotFoundException")
    void find_noHead() {
        cntt.setHeadOfDepartment(null);
        when(departmentRepo.findById("CNTT")).thenReturn(Optional.of(cntt));
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> service.findDepartment("CNTT"));
        assertEquals("Khoa/viện chưa có người phụ trách", ex.getMessage());
    }

    @Test
    @DisplayName("findDepartment: tra ve thong tin khoa + toi da 6 tai lieu moi nhat, moi nhat truoc")
    void find_recentResourcesLimitedAndSorted() {
        for (int i = 1; i <= 8; i++) {
            head.getStudyResources().add(resource(i, LocalDateTime.of(2026, 1, i, 8, 0)));
        }
        cntt.setHeadOfDepartment(head);
        when(departmentRepo.findById("CNTT")).thenReturn(Optional.of(cntt));

        DepartmentDetailResponse res = service.findDepartment("CNTT");

        assertEquals("CNTT", res.getDepartmentId());
        assertEquals("Cong nghe thong tin", res.getName());
        assertEquals("Mo ta khoa", res.getDescription());
        assertEquals("cntt@school.edu.vn", res.getEmail());
        assertEquals("0123", res.getPhone());
        assertEquals("A1", res.getLocation());
        assertEquals("http://cdn/logo.png", res.getLogoUrl());
        assertEquals(4L, res.getExamCount());
        assertEquals(9L, res.getDocumentCount());
        assertEquals(6, res.getRecentResources().size());
        assertEquals(List.of(8, 7, 6, 5, 4, 3),
                res.getRecentResources().stream().map(r -> r.getResourceId()).toList());
        assertEquals("CNTT", res.getRecentResources().get(0).getDepartmentId());
        assertEquals("f8.pdf", res.getRecentResources().get(0).getFiles().get(0).getFileName());
        assertEquals(108, res.getRecentResources().get(0).getFiles().get(0).getFileSize());
    }

    @Test
    @DisplayName("findDepartment: khoa co nguoi phu trach nhung chua dang tai lieu -> danh sach tai lieu rong")
    void find_noResources() {
        cntt.setHeadOfDepartment(head);
        when(departmentRepo.findById("CNTT")).thenReturn(Optional.of(cntt));
        assertTrue(service.findDepartment("CNTT").getRecentResources().isEmpty());
    }
}
