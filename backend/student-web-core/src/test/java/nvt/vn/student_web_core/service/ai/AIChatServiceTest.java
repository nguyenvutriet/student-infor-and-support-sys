package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.*;
import nvt.vn.student_web_core.payload.ai.faq.response.AIFaqResponse;
import nvt.vn.student_web_core.repository.ai.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AIChatServiceTest {
 @Mock AIConversationService conversations; @Mock AIMessageRepository messages;
 @Mock AIKnowledgeRetrievalService retrieval; @Mock AIAnswerGenerationService generation;
 @Mock AIKnowledgeChunkRepository chunks; @Mock AIMessageSourceRepository sources;
 @Mock AIFaqService faq; @Mock User user; @InjectMocks AIChatService service;
 @Test void rejectsNullQuestion(){assertThrows(IllegalArgumentException.class,()->service.chat(1L,user,null));verifyNoInteractions(faq,retrieval,generation);}
 @Test void rejectsBlankQuestion(){assertThrows(IllegalArgumentException.class,()->service.chat(1L,user,"  "));verifyNoInteractions(faq,retrieval,generation);}
 @Test void answersFromFaq(){AIConversation c=new AIConversation();when(conversations.getConversation(1L,user)).thenReturn(c);when(messages.save(any())).thenAnswer(i->i.getArgument(0));AIFaqResponse f=mock(AIFaqResponse.class);when(faq.findMatchingFaq("Học phí?")).thenReturn(Optional.of(f));when(f.getAnswer()).thenReturn("Tra cứu trên cổng sinh viên");AIMessage result=service.chat(1L,user," Học phí? ");assertEquals("Tra cứu trên cổng sinh viên",result.getContent());assertEquals("FAQ",result.getModelName());verifyNoInteractions(retrieval,generation);}
}
