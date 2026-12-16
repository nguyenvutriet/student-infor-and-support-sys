
package nvt.vn.student_web_core.service.ai;

import com.openai.client.OpenAIClient;
import com.openai.models.embeddings.CreateEmbeddingResponse;
import com.openai.models.embeddings.EmbeddingCreateParams;
import com.openai.models.embeddings.EmbeddingModel;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AIEmbeddingService {

    private final OpenAIClient openAIClient;

    private static final int VECTOR_SIZE = 1536;

    // Chuyển một đoạn văn bản thành vector embedding
    public List<Float> generateEmbedding(String text) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Nội dung cần tạo embedding không được để trống"
            );
        }

        try {
            EmbeddingCreateParams params =
                    EmbeddingCreateParams.builder()
                            .input(text.trim())
                            .model(EmbeddingModel.TEXT_EMBEDDING_3_SMALL)
                            .build();

            CreateEmbeddingResponse response =
                    openAIClient.embeddings().create(params);

            if (response.data().isEmpty()) {
                throw new IllegalStateException(
                        "OpenAI không trả về embedding"
                );
            }

            List<Float> embedding =
                    response.data().get(0).embedding();

            if (embedding.size() != VECTOR_SIZE) {
                throw new IllegalStateException(
                        "Vector không đúng kích thước 1536"
                );
            }

            return embedding;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Không thể tạo embedding từ OpenAI: " + e.getMessage(),
                    e
            );
        }
    }
}
