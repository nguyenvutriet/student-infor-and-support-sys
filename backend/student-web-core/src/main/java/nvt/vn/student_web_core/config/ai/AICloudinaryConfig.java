package nvt.vn.student_web_core.config.ai;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AICloudinaryConfig {

    @Bean(name = "aiCloudinary")
    public Cloudinary aiCloudinary(
            @Value("${cloudinary.ai.cloud-name}") String cloudName,
            @Value("${cloudinary.ai.api-key}") String apiKey,
            @Value("${cloudinary.ai.api-secret}") String apiSecret
    ) {
        return new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
    }
}
