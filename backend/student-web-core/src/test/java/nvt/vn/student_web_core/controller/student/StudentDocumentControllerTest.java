package nvt.vn.student_web_core.controller.student;

import nvt.vn.student_web_core.payload.DocumentResponse;
import nvt.vn.student_web_core.service.DocumentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentDocumentControllerTest {

    @Mock private DocumentService documentService;
    @InjectMocks private StudentDocumentController controller;

    @Test
    void testDepartments_whenCalled_delegatesAndReturnsDepartments() {
        List<Map<String, String>> expected = List.of(Map.of("departmentId", "CNTT", "name", "Công nghệ thông tin"));
        when(documentService.departments()).thenReturn(expected);

        List<Map<String, String>> result = controller.departments();

        assertSame(expected, result);
        verify(documentService).departments();
    }

    @Test
    void testList_whenDepartmentIdProvided_delegatesOnlyThatDepartment() {
        List<DocumentResponse> expected = List.of();
        when(documentService.studentList("CNTT", "quyết định")).thenReturn(expected);

        List<DocumentResponse> result = controller.list("CNTT", "quyết định");

        assertSame(expected, result);
        verify(documentService).studentList("CNTT", "quyết định");
        verify(documentService, never()).departments();
    }

    @Test
    void testList_whenDepartmentIdIsBlank_aggregatesDepartmentsAndSortsNewestFirst() {
        Map<String, String> cntt = Map.of("departmentId", "CNTT", "name", "CNTT");
        Map<String, String> dt = Map.of("departmentId", "DT", "name", "Đào tạo");
        LocalDateTime older = LocalDateTime.of(2026, 12, 1, 8, 0);
        LocalDateTime newer = LocalDateTime.of(2026, 12, 2, 8, 0);
        DocumentResponse oldDocument = new DocumentResponse(1, "01", "Cũ", null, older, older,
                "VISIBLE", "IN_EFFECT", "IN_EFFECT", "CNTT", "Staff", List.of(), List.of());
        DocumentResponse newDocument = new DocumentResponse(2, "02", "Mới", null, newer, newer,
                "VISIBLE", "IN_EFFECT", "IN_EFFECT", "DT", "Staff", List.of(), List.of());
        when(documentService.departments()).thenReturn(List.of(cntt, dt));
        when(documentService.studentList("CNTT", "học bổng")).thenReturn(List.of(oldDocument));
        when(documentService.studentList("DT", "học bổng")).thenReturn(List.of(newDocument));

        List<DocumentResponse> result = controller.list("  ", "học bổng");

        assertEquals(List.of(newDocument, oldDocument), result);
        verify(documentService).studentList("CNTT", "học bổng");
        verify(documentService).studentList("DT", "học bổng");
    }

    @Test
    void testDetail_whenIdProvided_delegatesAndReturnsDocument() {
        DocumentResponse expected = new DocumentResponse(9, "09", "Chi tiết", null, null, null,
                "VISIBLE", "IN_EFFECT", "IN_EFFECT", "CNTT", "Staff", List.of(), List.of());
        when(documentService.studentDetail(9)).thenReturn(expected);

        DocumentResponse result = controller.detail(9);

        assertSame(expected, result);
        verify(documentService).studentDetail(9);
    }
}
