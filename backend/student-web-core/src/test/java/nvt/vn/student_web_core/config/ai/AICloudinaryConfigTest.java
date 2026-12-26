package nvt.vn.student_web_core.config.ai;

import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AICloudinaryConfigTest {
    @Test void createsCloudinaryWithProvidedCredentials() {
        Cloudinary cloudinary = new AICloudinaryConfig()
                .aiCloudinary("demo-cloud", "demo-key", "demo-secret");
        assertNotNull(cloudinary);
        assertNotNull(cloudinary.config);
        assertEquals("demo-cloud", cloudinary.config.cloudName);
        assertEquals("demo-key", cloudinary.config.apiKey);
        assertEquals("demo-secret", cloudinary.config.apiSecret);
        assertTrue(cloudinary.config.secure);
    }
}
