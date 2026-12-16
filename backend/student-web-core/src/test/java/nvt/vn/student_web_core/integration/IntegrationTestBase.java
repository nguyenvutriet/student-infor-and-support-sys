package nvt.vn.student_web_core.integration;

import jakarta.servlet.http.Cookie;

import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Admin;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.Staff;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;

import nvt.vn.student_web_core.repository.UserRepo;

import nvt.vn.student_web_core.service.CloudinaryService;
import nvt.vn.student_web_core.service.OtpMailService;
import nvt.vn.student_web_core.service.ai.AIEmbeddingService;
import nvt.vn.student_web_core.service.ai.QdrantService;

import com.openai.client.OpenAIClient;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import org.testcontainers.DockerClientFactory;
import org.testcontainers.mysql.MySQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("integration")
abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Passw0rd!123";

    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4")
            .withDatabaseName("student_it")
            .withUsername("it_user")
            .withPassword("it_pass");

    @BeforeAll
    static void requireDocker() {
        Assumptions.assumeTrue(
                DockerClientFactory.instance().isDockerAvailable(),
                "Khong co Docker - bo qua integration test"
        );
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        MYSQL.start();

        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    // Mock OpenAI client
    @MockitoBean
    protected OpenAIClient openAIClient;

    // Mock AI embedding service
    @MockitoBean
    protected AIEmbeddingService aiEmbeddingService;

    // Mock Qdrant service
    @MockitoBean
    protected QdrantService qdrantService;

    // Mock Cloudinary
    @MockitoBean
    protected CloudinaryService cloudinaryService;

    // Mock email service
    @MockitoBean
    protected OtpMailService otpMailService;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    protected UserRepo userRepo;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Value("${spring.app.jwtCookieName}")
    protected String jwtCookieName;

    protected MockMvc mvc;

    @BeforeEach
    void buildMockMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }

    protected static String uid(String prefix) {
        return prefix + "_"
                + UUID.randomUUID().toString().substring(0, 8);
    }

    protected User createUser(
            Role role,
            String userId,
            AccountStatus status
    ) {
        User user = switch (role) {
            case STUDENT -> new Student();
            case STAFF -> new Staff();
            case ADMIN -> new Admin();
        };

        user.setUserId(userId);
        user.setFullName("Nguoi dung " + userId);
        user.setEmail(userId + "@test.local");
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setStatus(status);

        return userRepo.save(user);
    }

    protected User createUser(Role role) {
        return createUser(
                role,
                uid(role.name().toLowerCase()),
                AccountStatus.ACTIVE
        );
    }

    protected Cookie loginAs(String userId) throws Exception {
        MvcResult result = mvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json(
                                        "username", userId,
                                        "password", PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andReturn();

        Cookie cookie = result.getResponse().getCookie(jwtCookieName);

        assertNotNull(
                cookie,
                "Dang nhap thanh cong phai tra ve cookie JWT"
        );

        return cookie;
    }

    protected static String json(String... keyValues) {
        StringBuilder sb = new StringBuilder("{");

        for (int i = 0; i < keyValues.length; i += 2) {
            if (i > 0) {
                sb.append(',');
            }

            sb.append('"')
                    .append(keyValues[i])
                    .append("\":\"")
                    .append(keyValues[i + 1])
                    .append('"');
        }

        return sb.append('}').toString();
    }
}

