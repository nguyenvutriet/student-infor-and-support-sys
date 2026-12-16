
package nvt.vn.student_web_core.ai;

import nvt.vn.student_web_core.service.ai.AIEmbeddingService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AIEmbeddingServiceTest {

    @Autowired
    private AIEmbeddingService embeddingService;

    @Test
    void testGenerateEmbedding() {

        String text =
                "Điều kiện xét học bổng khuyến khích học tập là gì?";

        List<Float> vector =
                embeddingService.generateEmbedding(text);

        assertNotNull(vector);
        assertEquals(1536, vector.size());

        System.out.println("Vector size: " + vector.size());
        System.out.println("First 5 values: "
                + vector.subList(0, 5));
    }
}
