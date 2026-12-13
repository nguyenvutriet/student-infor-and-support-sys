package nvt.vn.student_web_core.controller.staff;

import nvt.vn.student_web_core.model.ViewStatus;
import nvt.vn.student_web_core.payload.DocumentRequest;
import nvt.vn.student_web_core.payload.DocumentResponse;
import nvt.vn.student_web_core.service.DocumentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {

    @Mock private DocumentService documentService;
    @InjectMocks private DocumentController controller;

    @Test
    void testList_whenTitleProvided_delegatesTitleToServiceAndReturnsResult() {
        List<DocumentResponse> expected = List.of();
        when(documentService.staffList("quyết định")).thenReturn(expected);

        Object result = controller.list("quyết định");

        assertSame(expected, result);
        verify(documentService).staffList("quyết định");
    }

    @Test
    void testDetail_whenIdProvided_delegatesAndReturnsDetail() {
        DocumentResponse expected = new DocumentResponse(7, "01/QD", "Tiêu đề", "Nội dung", null, null,
                "VISIBLE", "IN_EFFECT", "IN_EFFECT", "CNTT", "Staff", List.of(), List.of());
        when(documentService.staffDetail(7)).thenReturn(expected);

        Object result = controller.detail(7);

        assertSame(expected, result);
        verify(documentService).staffDetail(7);
    }

    @Test
    void testCreate_whenDataAndFilesProvided_delegatesBothToService() {
        DocumentRequest request = new DocumentRequest("01/QD", "Tiêu đề", "Nội dung", "IN_EFFECT", null, List.of());
        List<MultipartFile> files = List.of(new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[]{1}));
        DocumentResponse expected = new DocumentResponse(7, "01/QD", "Tiêu đề", "Nội dung", null, null,
                "VISIBLE", "IN_EFFECT", "IN_EFFECT", "CNTT", "Staff", List.of(), List.of());
        when(documentService.create(request, files)).thenReturn(expected);

        Object result = controller.create(request, files);

        assertSame(expected, result);
        verify(documentService).create(request, files);
    }

    @Test
    void testUpdate_whenIdDataAndFilesProvided_delegatesToService() {
        DocumentRequest request = new DocumentRequest("01/QD", "Tiêu đề mới", "Nội dung", "IN_EFFECT", List.of(), List.of());
        DocumentResponse expected = new DocumentResponse(7, "01/QD", "Tiêu đề mới", "Nội dung", null, null,
                "VISIBLE", "IN_EFFECT", "IN_EFFECT", "CNTT", "Staff", List.of(), List.of());
        when(documentService.update(7, request, null)).thenReturn(expected);

        Object result = controller.update(7, request, null);

        assertSame(expected, result);
        verify(documentService).update(7, request, null);
    }

    @Test
    void testVisibility_whenStatusProvided_delegatesStatusAndId() {
        DocumentResponse expected = new DocumentResponse(7, "01/QD", "Tiêu đề", "Nội dung", null, null,
                "HIDDEN", "IN_EFFECT", "IN_EFFECT", "CNTT", "Staff", List.of(), List.of());
        when(documentService.setVisibility(7, ViewStatus.HIDDEN)).thenReturn(expected);

        Object result = controller.visibility(7, ViewStatus.HIDDEN);

        assertSame(expected, result);
        verify(documentService).setVisibility(7, ViewStatus.HIDDEN);
    }
}
