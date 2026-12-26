package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.repository.ai.AIKnowledgeChunkRepository;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AIKnowledgeRetrievalServiceTest {
 AIEmbeddingService embedding=mock(AIEmbeddingService.class);QdrantService qdrant=mock(QdrantService.class);AIKnowledgeChunkRepository repo=mock(AIKnowledgeChunkRepository.class);
 AIKnowledgeRetrievalService service=new AIKnowledgeRetrievalService(embedding,qdrant,repo);
 @Test void rejectsNullQuestion(){assertThrows(IllegalArgumentException.class,()->service.retrieve(null,5));verifyNoInteractions(embedding,qdrant,repo);}
 @Test void rejectsBlankQuestion(){assertThrows(IllegalArgumentException.class,()->service.retrieve(" ",5));verifyNoInteractions(embedding,qdrant,repo);}
 @Test void rejectsNonPositiveTopK(){assertThrows(IllegalArgumentException.class,()->service.retrieve("Quy chế",0));verifyNoInteractions(embedding,qdrant,repo);}
}
