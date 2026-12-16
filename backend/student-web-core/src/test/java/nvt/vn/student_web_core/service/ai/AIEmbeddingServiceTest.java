package nvt.vn.student_web_core.service.ai;
import com.openai.client.OpenAIClient;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AIEmbeddingServiceTest {
 @Test void rejectsNullText(){OpenAIClient c=mock(OpenAIClient.class);assertThrows(IllegalArgumentException.class,()->new AIEmbeddingService(c).generateEmbedding(null));verifyNoInteractions(c);}
 @Test void rejectsBlankText(){OpenAIClient c=mock(OpenAIClient.class);assertThrows(IllegalArgumentException.class,()->new AIEmbeddingService(c).generateEmbedding(" "));verifyNoInteractions(c);}
}
