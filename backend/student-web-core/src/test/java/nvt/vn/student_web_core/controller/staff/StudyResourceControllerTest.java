package nvt.vn.student_web_core.controller.staff;

import nvt.vn.student_web_core.model.ViewStatus;
import nvt.vn.student_web_core.payload.staff.StudyResourceRequest;
import nvt.vn.student_web_core.payload.StudyResourceResponse;
import nvt.vn.student_web_core.service.StudyResourceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyResourceControllerTest {

    @Mock private StudyResourceService service;
    @InjectMocks private StudyResourceController controller;

    @Test
    void testList_whenCalled_delegatesAndReturnsResourceList() {
        when(service.list()).thenReturn(List.of());

        Object result = controller.list();

        assertEquals(List.of(), result);
        verify(service).list();
    }

    @Test
    void testDetail_whenIdProvided_delegatesAndReturnsResource() {
        StudyResourceResponse expected = new StudyResourceResponse(5, "Tài liệu", null,
                "DOCUMENT", "VISIBLE", null, "Staff", List.of());
        when(service.detail(5)).thenReturn(expected);

        Object result = controller.detail(5);

        assertSame(expected, result);
        verify(service).detail(5);
    }

    @Test
    void testCreate_whenValidRequestAndFilesProvided_delegatesToService() {
        StudyResourceRequest request = new StudyResourceRequest("Đề thi", "Mô tả", "EXAM", null);
        StudyResourceResponse expected = new StudyResourceResponse(5, "Đề thi", "Mô tả",
                "EXAM", "VISIBLE", null, "Staff", List.of());
        when(service.create(request, null)).thenReturn(expected);

        Object result = controller.create(request, null);

        assertSame(expected, result);
        verify(service).create(request, null);
    }

    @Test
    void testUpdate_whenIdRequestAndFilesProvided_delegatesToService() {
        StudyResourceRequest request = new StudyResourceRequest("Đề thi mới", null, "DOCUMENT", List.of("file-1"));
        StudyResourceResponse expected = new StudyResourceResponse(5, "Đề thi mới", null,
                "DOCUMENT", "VISIBLE", null, "Staff", List.of());
        when(service.update(5, request, null)).thenReturn(expected);

        Object result = controller.update(5, request, null);

        assertSame(expected, result);
        verify(service).update(5, request, null);
    }

    @Test
    void testVisibility_whenStatusProvided_delegatesStatusAndId() {
        StudyResourceResponse expected = new StudyResourceResponse(5, "Tài liệu", null,
                "DOCUMENT", "HIDDEN", null, "Staff", List.of());
        when(service.setVisibility(5, ViewStatus.HIDDEN)).thenReturn(expected);

        Object result = controller.visibility(5, ViewStatus.HIDDEN);

        assertSame(expected, result);
        verify(service).setVisibility(5, ViewStatus.HIDDEN);
    }

    @Test
    void testDelete_whenIdProvided_callsDeleteWithoutReturnValue() {
        controller.delete(5);

        verify(service).delete(5);
        verifyNoMoreInteractions(service);
    }
}
