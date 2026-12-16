package nvt.vn.student_web_core.controller.ai;

import nvt.vn.student_web_core.service.ai.AIFaqService;
import nvt.vn.student_web_core.service.ai.AIFaqCategoryService;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqCategoryResponse;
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
class AIFaqControllerTest {
    @Mock AIFaqService faqService;
    @Mock AIFaqCategoryService categoryService;
    @InjectMocks AIFaqController controller;

    @Test void getActiveFaqs_returnsServiceResult() {
        List<AIFaqResponse> expected = List.of(mock(AIFaqResponse.class));
        when(faqService.getActiveFaqs()).thenReturn(expected);
        var response = controller.getActiveFaqs();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expected, response.getBody());
        verify(faqService).getActiveFaqs();
    }

    @Test void getFaqsByCategory_passesCategoryId() {
        List<AIFaqResponse> expected = List.of(mock(AIFaqResponse.class));
        when(faqService.getFaqsByCategory(7L)).thenReturn(expected);
        var response = controller.getFaqsByCategory(7L);
        assertSame(expected, response.getBody());
        verify(faqService).getFaqsByCategory(7L);
    }

    @Test void searchFaqs_passesKeyword() {
        List<AIFaqResponse> expected = List.of(mock(AIFaqResponse.class));
        when(faqService.searchFaqs("hoc phi")).thenReturn(expected);
        var response = controller.searchFaqs("hoc phi");
        assertSame(expected, response.getBody());
        verify(faqService).searchFaqs("hoc phi");
    }

    @Test void getCategories_returnsActiveCategories() {
        List<AIFaqCategoryResponse> expected = List.of(mock(AIFaqCategoryResponse.class));
        when(categoryService.getActiveCategories()).thenReturn(expected);
        var response = controller.getCategories();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(expected, response.getBody());
        verify(categoryService).getActiveCategories();
    }
}
