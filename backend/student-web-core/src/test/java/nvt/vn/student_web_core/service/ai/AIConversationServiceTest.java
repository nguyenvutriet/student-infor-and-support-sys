package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.AIConversation;
import nvt.vn.student_web_core.repository.ai.*;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AIConversationServiceTest {
 AIConversationRepository repo=mock(AIConversationRepository.class); AIMessageRepository messages=mock(AIMessageRepository.class);
 AIMessageSourceRepository sources=mock(AIMessageSourceRepository.class); AIFeedbackRepository feedback=mock(AIFeedbackRepository.class);
 AIConversationService service=new AIConversationService(repo,messages,sources,feedback);
 @Test void createsConversationWithDefaultTitle(){User u=mock(User.class);when(repo.save(any())).thenAnswer(i->i.getArgument(0));AIConversation c=service.createConversation(u," ");assertEquals("Cuộc trò chuyện mới",c.getTitle());assertSame(u,c.getUser());}
 @Test void trimsConversationTitle(){when(repo.save(any())).thenAnswer(i->i.getArgument(0));assertEquals("Hỗ trợ học tập",service.createConversation(mock(User.class)," Hỗ trợ học tập ").getTitle());}
 @Test void throwsWhenConversationNotFound(){User u=mock(User.class);when(u.getUserId()).thenReturn("SV001");when(repo.findByConversationIdAndUser_UserId(9L,"SV001")).thenReturn(Optional.empty());assertThrows(IllegalArgumentException.class,()->service.getConversation(9L,u));}
}
