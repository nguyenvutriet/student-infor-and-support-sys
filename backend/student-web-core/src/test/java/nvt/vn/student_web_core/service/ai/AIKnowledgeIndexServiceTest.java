package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.model.ai.*;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeChunkRepository;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AIKnowledgeIndexServiceTest {
 AIKnowledgeChunkRepository repo=mock(AIKnowledgeChunkRepository.class);AIEmbeddingService embedding=mock(AIEmbeddingService.class);QdrantService qdrant=mock(QdrantService.class);AIKnowledgeIndexService service=new AIKnowledgeIndexService(repo,embedding,qdrant);
 @Test void throwsWhenChunkMissing(){when(repo.findById(2L)).thenReturn(Optional.empty());assertThrows(RuntimeException.class,()->service.indexChunk(2L));verifyNoInteractions(embedding,qdrant);}
 @Test void rejectsDocumentNotReady(){AIKnowledgeDocument d=new AIKnowledgeDocument();d.setStatus(AIKnowledgeStatus.PENDING);AIKnowledgeChunk c=new AIKnowledgeChunk();c.setDocument(d);when(repo.findById(2L)).thenReturn(Optional.of(c));assertThrows(IllegalStateException.class,()->service.indexChunk(2L));verifyNoInteractions(embedding,qdrant);}
 @Test void rejectsEmptyDocumentChunks(){when(repo.findByDocument_DocumentId(5L)).thenReturn(List.of());assertThrows(IllegalStateException.class,()->service.indexDocument(5L));}
}
