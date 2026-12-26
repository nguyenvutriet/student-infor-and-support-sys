
package nvt.vn.student_web_core.service.ai;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QdrantServiceTest {

    private QdrantService createService(int vectorSize) {
        RestClient.Builder builder = mock(RestClient.Builder.class);
        RestClient restClient = mock(RestClient.class);

        // Mock chuỗi gọi builder
        when(builder.baseUrl(anyString())).thenReturn(builder);
        when(builder.defaultHeader(anyString(), any(String[].class)))
                .thenReturn(builder);
        when(builder.build()).thenReturn(restClient);

        return new QdrantService(
                builder,
                mock(ObjectMapper.class),
                "http://localhost:6333",
                "test-key",
                "knowledge",
                vectorSize
        );
    }

    @Test
    void rejectsNullVector() {
        QdrantService service = createService(3);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.saveVector(
                        1L, 2L, null, "GENERAL", null
                )
        );
    }

    @Test
    void rejectsWrongVectorDimension() {
        QdrantService service = createService(3);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.saveVector(
                        1L, 2L, List.of(0.1f, 0.2f),
                        "GENERAL", null
                )
        );
    }

    @Test
    void rejectsInvalidSearchLimit() {
        QdrantService service = createService(2);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.searchSimilarVectors(
                        List.of(0.1f, 0.2f), 0
                )
        );
    }
}
