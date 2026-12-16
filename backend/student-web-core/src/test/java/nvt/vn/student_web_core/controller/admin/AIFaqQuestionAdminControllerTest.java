package nvt.vn.student_web_core.controller.admin;

import nvt.vn.student_web_core.payload.ai.faq.request.AIFaqQuestionRequest;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqQuestionResponse;
import nvt.vn.student_web_core.service.ai.AIFaqQuestionService;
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
class AIFaqQuestionAdminControllerTest {
    @Mock AIFaqQuestionService questionService;
    @InjectMocks AIFaqQuestionAdminController controller;

    @Test void getQuestions_returnsList() {
        List<AIFaqQuestionResponse> expected = List.of(mock(AIFaqQuestionResponse.class));
        when(questionService.getQuestions(6L)).thenReturn(expected);
        assertSame(expected, controller.getQuestions(6L).getBody());
    }

    @Test void createQuestion_returnsCreated() {
        AIFaqQuestionRequest request = new AIFaqQuestionRequest();
        AIFaqQuestionResponse expected = mock(AIFaqQuestionResponse.class);
        when(questionService.createQuestion(6L, request)).thenReturn(expected);
        var response = controller.createQuestion(6L, request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(expected, response.getBody());
    }

    @Test void deleteQuestion_returnsNoContent() {
        var response = controller.deleteQuestion(6L, 8L);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(questionService).deleteQuestion(6L, 8L);
    }
}
