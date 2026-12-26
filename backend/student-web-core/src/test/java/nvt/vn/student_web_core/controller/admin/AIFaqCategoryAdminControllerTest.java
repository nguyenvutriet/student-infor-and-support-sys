package nvt.vn.student_web_core.controller.admin;

import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqCategoryRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqCategoryResponse;
import nvt.vn.student_web_core.service.ai.AIFaqCategoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIFaqCategoryAdminControllerTest {
    @Mock AIFaqCategoryService categoryService;
    @InjectMocks AIFaqCategoryAdminController controller;

    @Test void getAllCategories_returnsList() {
        List<AIFaqCategoryResponse> expected = List.of(mock(AIFaqCategoryResponse.class));
        when(categoryService.getAllCategories()).thenReturn(expected);
        assertSame(expected, controller.getAllCategories().getBody());
    }

    @Test void getCategoryById_passesId() {
        AIFaqCategoryResponse expected = mock(AIFaqCategoryResponse.class);
        when(categoryService.getCategoryById(2L)).thenReturn(expected);
        assertSame(expected, controller.getCategoryById(2L).getBody());
    }

    @Test void createCategory_returnsCreated() {
        AIFaqCategoryRequest request = new AIFaqCategoryRequest();
        AIFaqCategoryResponse expected = mock(AIFaqCategoryResponse.class);
        when(categoryService.createCategory(request)).thenReturn(expected);
        var response = controller.createCategory(request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(expected, response.getBody());
    }

    @Test void updateCategory_returnsUpdated() {
        AIFaqCategoryRequest request = new AIFaqCategoryRequest();
        AIFaqCategoryResponse expected = mock(AIFaqCategoryResponse.class);
        when(categoryService.updateCategory(2L, request)).thenReturn(expected);
        assertSame(expected, controller.updateCategory(2L, request).getBody());
    }

    @Test void deleteCategory_returnsNoContent() {
        assertEquals(HttpStatus.NO_CONTENT, controller.deleteCategory(2L).getStatusCode());
        verify(categoryService).deleteCategory(2L);
    }

    @Test void toggleCategoryStatus_returnsUpdated() {
        AIFaqCategoryResponse expected = mock(AIFaqCategoryResponse.class);
        when(categoryService.toggleCategoryStatus(2L)).thenReturn(expected);
        assertSame(expected, controller.toggleCategoryStatus(2L).getBody());
    }
}
