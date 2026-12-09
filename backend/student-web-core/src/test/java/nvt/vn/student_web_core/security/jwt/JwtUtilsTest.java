package nvt.vn.student_web_core.security.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("01234567890123456789012345678901".getBytes());

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", 60_000);
        ReflectionTestUtils.setField(jwtUtils, "jwtCookie", "jwt");
    }

    @Test
    void tokenHopLe_layDuocUsername() {
        String token = jwtUtils.generateTokenFromUsername("sv001");
        assertTrue(jwtUtils.validateJwtToken(token));
        assertEquals("sv001", jwtUtils.getUserNameFromJwtToken(token));
    }

    @Test
    void tokenSaiDinhDang_biTuChoi() {
        assertFalse(jwtUtils.validateJwtToken("khong-phai-jwt"));
    }

    @Test
    void tokenRong_biTuChoi() {
        assertFalse(jwtUtils.validateJwtToken(""));
    }

    @Test
    void tokenHetHan_biTuChoi() {
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", -1000);
        String token = jwtUtils.generateTokenFromUsername("sv001");
        assertFalse(jwtUtils.validateJwtToken(token));
    }

    @Test
    void cookieXoa_coMaxAgeBang0() {
        assertEquals(0, jwtUtils.getCleanJwtCookie().getMaxAge().getSeconds());
    }
}
