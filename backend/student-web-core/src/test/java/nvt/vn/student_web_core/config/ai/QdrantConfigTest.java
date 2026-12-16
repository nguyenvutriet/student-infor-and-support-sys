package nvt.vn.student_web_core.config.ai;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;

class QdrantConfigTest {
    @Test void restClientBuilder_returnsBuilder() {
        RestClient.Builder builder = new QdrantConfig().restClientBuilder();
        assertNotNull(builder);
        assertNotNull(builder.build());
    }
}
