package nvt.vn.student_web_core.controller.student;

import nvt.vn.student_web_core.model.ResourceType;
import nvt.vn.student_web_core.payload.student.DepartmentDetailResponse;
import nvt.vn.student_web_core.payload.student.DepartmentSummaryResponse;
import nvt.vn.student_web_core.payload.student.ResourceSearchResponse;
import nvt.vn.student_web_core.payload.student.StudyResourceDetailResponse;
import nvt.vn.student_web_core.payload.student.StudyResourceSummaryResponse;
import nvt.vn.student_web_core.service.DepartmentService;
import nvt.vn.student_web_core.service.StudyService;
import nvt.vn.student_web_core.util.AuthUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("StudyController - goc hoc tap cua sinh vien")
class StudyControllerTest {

    @Mock
    private StudyService studyService;
    @Mock
    private AuthUtil authUtil;
    @Mock
    private DepartmentService departmentService;

    @InjectMocks
    private StudyController controller;

    @Test
    @DisplayName("GET /departments: danh sach khoa/vien")
    void departments() {
        List<DepartmentSummaryResponse> list = List.of(new DepartmentSummaryResponse());
        when(departmentService.getAllDepartment()).thenReturn(list);

        ResponseEntity<List<DepartmentSummaryResponse>> res = controller.getDepartments();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(list, res.getBody());
    }

    @Test
    @DisplayName("GET /resources/latest?limit=")
    void latest() {
        List<StudyResourceSummaryResponse> list = List.of(new StudyResourceSummaryResponse());
        when(studyService.getHotResources(10)).thenReturn(list);

        ResponseEntity<List<StudyResourceSummaryResponse>> res = controller.getLatestResource(10);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(list, res.getBody());
    }

    @Test
    @DisplayName("GET /departments/{id}")
    void department() {
        DepartmentDetailResponse detail = new DepartmentDetailResponse();
        when(departmentService.findDepartment("CNTT")).thenReturn(detail);

        ResponseEntity<DepartmentDetailResponse> res = controller.getDepartment("CNTT");

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(detail, res.getBody());
    }

    @Test
    @DisplayName("GET /departments/{id}/resources?type=&keyword=&year=")
    void lookup() {
        ResourceSearchResponse out = new ResourceSearchResponse();
        when(studyService.lookupResourceByDepartment("CNTT", ResourceType.EXAM, "kw", 2026)).thenReturn(out);

        ResponseEntity<ResourceSearchResponse> res = controller.lookupResourceByDepartment("CNTT", ResourceType.EXAM, "kw", 2026);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(out, res.getBody());
    }

    @Test
    @DisplayName("GET /resources/{id}")
    void resourceDetail() {
        StudyResourceDetailResponse detail = new StudyResourceDetailResponse();
        when(studyService.getResourceDetail(7)).thenReturn(detail);

        ResponseEntity<StudyResourceDetailResponse> res = controller.getResourceDetail(7);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(detail, res.getBody());
    }
}
