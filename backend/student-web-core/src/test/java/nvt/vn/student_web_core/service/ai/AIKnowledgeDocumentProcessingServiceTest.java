package nvt.vn.student_web_core.service.ai;
import nvt.vn.student_web_core.model.ai.*;
import nvt.vn.student_web_core.repository.ai.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
class AIKnowledgeDocumentProcessingServiceTest {
 AIKnowledgeDocumentRepository docs=mock(AIKnowledgeDocumentRepository.class);AIKnowledgeChunkRepository chunks=mock(AIKnowledgeChunkRepository.class);
 AITextExtractionService extraction=mock(AITextExtractionService.class);AIChunkingService chunking=mock(AIChunkingService.class);AIKnowledgeIndexService indexing=mock(AIKnowledgeIndexService.class);QdrantService qdrant=mock(QdrantService.class);
 AIKnowledgeDocumentProcessingService service=new AIKnowledgeDocumentProcessingService(docs,chunks,extraction,chunking,indexing,qdrant);
 @Test void rejectsMissingDocument(){when(docs.findById(1L)).thenReturn(Optional.empty());assertThrows(IllegalArgumentException.class,()->service.processDocument(1L));verifyNoInteractions(extraction,chunking,indexing);}
 @Test void rejectsWrongStatus(){AIKnowledgeDocument d=new AIKnowledgeDocument();d.setStatus(AIKnowledgeStatus.PENDING);when(docs.findById(1L)).thenReturn(Optional.of(d));assertThrows(IllegalStateException.class,()->service.processDocument(1L));verifyNoInteractions(extraction,chunking,indexing);}
 @Test void marksFailedWhenExtractionIsBlank(){AIKnowledgeDocument d=new AIKnowledgeDocument();d.setStatus(AIKnowledgeStatus.PROCESSING);d.setFileUrl("https://res.cloudinary.com/demo/a.pdf");d.setFileType("PDF");when(docs.findById(1L)).thenReturn(Optional.of(d));when(extraction.extractText(anyString(),anyString())).thenReturn(" ");assertThrows(IllegalStateException.class,()->service.processDocument(1L));assertEquals(AIKnowledgeStatus.FAILED,d.getStatus());verify(docs).save(d);}
 @Test void marksApprovedAfterIndexing(){AIKnowledgeDocument d=new AIKnowledgeDocument();d.setStatus(AIKnowledgeStatus.PROCESSING);d.setFileUrl("https://res.cloudinary.com/demo/a.pdf");d.setFileType("PDF");AIKnowledgeChunk ch=new AIKnowledgeChunk();ch.setChunkId(8L);when(docs.findById(1L)).thenReturn(Optional.of(d));when(extraction.extractText(anyString(),anyString())).thenReturn("Nội dung");when(chunking.splitIntoChunks(anyString())).thenReturn(List.of("Chunk"));when(chunks.saveAll(anyList())).thenReturn(List.of(ch));service.processDocument(1L);assertEquals(AIKnowledgeStatus.APPROVED,d.getStatus());verify(indexing).indexChunk(8L);}
}
