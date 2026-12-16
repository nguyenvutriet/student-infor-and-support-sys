package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ai.*;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeDocumentRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AIKnowledgeDocumentServiceTest {
 AIKnowledgeDocumentRepository repo=mock(AIKnowledgeDocumentRepository.class);AIKnowledgeDocumentProcessingService processing=mock(AIKnowledgeDocumentProcessingService.class);AICloudinaryService cloudinary=mock(AICloudinaryService.class);
 AIKnowledgeDocumentService service=new AIKnowledgeDocumentService(repo,processing,cloudinary);
 @Test void approveRejectsMissingDocument(){when(repo.findById(1L)).thenReturn(Optional.empty());assertThrows(IllegalArgumentException.class,()->service.approveDocument(1L,mock(User.class)));verify(processing,never()).processDocument(anyLong());}
 @Test void approveRejectsNonPendingDocument(){AIKnowledgeDocument d=new AIKnowledgeDocument();d.setStatus(AIKnowledgeStatus.APPROVED);when(repo.findById(1L)).thenReturn(Optional.of(d));assertThrows(IllegalStateException.class,()->service.approveDocument(1L,mock(User.class)));verify(processing,never()).processDocument(anyLong());}
 @Test void rejectChangesStatus(){AIKnowledgeDocument d=new AIKnowledgeDocument();d.setStatus(AIKnowledgeStatus.PENDING);when(repo.findById(1L)).thenReturn(Optional.of(d));when(repo.save(any())).thenAnswer(i->i.getArgument(0));assertEquals("REJECTED",service.rejectDocument(1L,mock(User.class)).getStatus());}
}
