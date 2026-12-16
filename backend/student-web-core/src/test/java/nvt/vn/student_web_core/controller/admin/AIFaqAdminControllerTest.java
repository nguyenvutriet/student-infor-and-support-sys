package nvt.vn.student_web_core.controller.admin;

import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.service.ai.AIFaqService;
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
class AIFaqAdminControllerTest {
    @Mock AIFaqService faqService;
    @InjectMocks AIFaqAdminController controller;

    @Test void getAllFaqs_returnsList() {
        List<AIFaqResponse> expected = List.of(mock(AIFaqResponse.class));
        when(faqService.getAllFaqs()).thenReturn(expected);
        assertSame(expected, controller.getAllFaqs().getBody());
    }

    @Test void getFaqById_passesId() {
        AIFaqResponse expected = mock(AIFaqResponse.class);
        when(faqService.getFaqById(3L)).thenReturn(expected);
        assertSame(expected, controller.getFaqById(3L).getBody());
    }

    @Test void searchFaqs_passesKeyword() {
        List<AIFaqResponse> expected = List.of(mock(AIFaqResponse.class));
        when(faqService.searchFaqs("hoc bong")).thenReturn(expected);
        assertSame(expected, controller.searchFaqs("hoc bong").getBody());
    }

    @Test void createFaq_returnsCreated() {
        AIFaqRequest request = new AIFaqRequest();
        AIFaqResponse expected = mock(AIFaqResponse.class);
        when(faqService.createFaq(request)).thenReturn(expected);
        var response = controller.createFaq(request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(expected, response.getBody());
    }

    @Test void updateFaq_returnsUpdatedFaq() {
        AIFaqRequest request = new AIFaqRequest();
        AIFaqResponse expected = mock(AIFaqResponse.class);
        when(faqService.updateFaq(4L, request)).thenReturn(expected);
        assertSame(expected, controller.updateFaq(4L, request).getBody());
    }

    @Test void deleteFaq_returnsNoContent() {
        var response = controller.deleteFaq(4L);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(faqService).deleteFaq(4L);
    }

    @Test void toggleFaqStatus_returnsUpdatedStatus() {
        AIFaqResponse expected = mock(AIFaqResponse.class);
        when(faqService.toggleFaqStatus(4L)).thenReturn(expected);
        assertSame(expected, controller.toggleFaqStatus(4L).getBody());
    }
}
