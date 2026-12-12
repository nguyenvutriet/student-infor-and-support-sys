package nvt.vn.student_web_core.security.jwt;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.Cookie;
import nvt.vn.student_web_core.security.services.UserDetailsImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("JwtUtils - bo sung: cookie, token gia mao")
class JwtUtilsExtraTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("01234567890123456789012345678901".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("ABCDEFGHIJKLMNOPQRSTUVWXYZ012345".getBytes());

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", 60_000);
        ReflectionTestUtils.setField(jwtUtils, "jwtCookie", "jwt");
        ReflectionTestUtils.setField(jwtUtils, "cookieSecure", true);
        ReflectionTestUtils.setField(jwtUtils, "cookieSameSite", "Strict");
    }

    @Test
    @DisplayName("getJwtFromCookies doc dung cookie theo ten")
    void getJwtFromCookies_found() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"), new Cookie("jwt", "abc.def.ghi"));
        assertEquals("abc.def.ghi", jwtUtils.getJwtFromCookies(request));
    }

    @Test
    @DisplayName("getJwtFromCookies tra ve null khi khong co cookie")
    void getJwtFromCookies_missing() {
        assertNull(jwtUtils.getJwtFromCookies(new MockHttpServletRequest()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"));
        assertNull(jwtUtils.getJwtFromCookies(request));
    }

    @Test
    @DisplayName("generateJwtCookie: HttpOnly, Secure, SameSite, path /api, maxAge = han token")
    void generateJwtCookie_attributes() {
        UserDetailsImpl user = new UserDetailsImpl("sv001", "A", "a@x", "pw",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")), true);
        ResponseCookie cookie = jwtUtils.generateJwtCookie(user);

        assertEquals("jwt", cookie.getName());
        assertEquals("/api", cookie.getPath());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.isSecure());
        assertEquals("Strict", cookie.getSameSite());
        assertEquals(60, cookie.getMaxAge().getSeconds());
        assertEquals("sv001", jwtUtils.getUserNameFromJwtToken(cookie.getValue()));
    }

    @Test
    @DisplayName("getCleanJwtCookie: HttpOnly, path /api, het han ngay")
    void cleanCookie_attributes() {
        ResponseCookie cookie = jwtUtils.getCleanJwtCookie();
        assertEquals("jwt", cookie.getName());
        assertEquals("/api", cookie.getPath());
        assertTrue(cookie.isHttpOnly());
        assertEquals(0, cookie.getMaxAge().getSeconds());
    }

    @Test
    @DisplayName("Token ky bang khoa khac khong bao gio duoc chap nhan")
    void forgedToken_isNeverAccepted() {
        JwtUtils attacker = new JwtUtils();
        ReflectionTestUtils.setField(attacker, "jwtSecret", OTHER_SECRET);
        ReflectionTestUtils.setField(attacker, "jwtExpirationMs", 60_000);
        String forged = attacker.generateTokenFromUsername("admin");

        boolean accepted;
        try {
            accepted = jwtUtils.validateJwtToken(forged);
        } catch (JwtException e) {
            accepted = false;
        }
        assertFalse(accepted);
    }

    @Test
    @DisplayName("Token khong chu ky (unsecured JWT) bi tu choi")
    void unsignedToken_isRejected() {
        String unsigned = Jwts.builder().subject("admin").compact();
        boolean accepted;
        try {
            accepted = jwtUtils.validateJwtToken(unsigned);
        } catch (JwtException e) {
            accepted = false;
        }
        assertFalse(accepted);
    }

    @Test
    @DisplayName("Token null bi tu choi")
    void nullToken_isRejected() {
        assertFalse(jwtUtils.validateJwtToken(null));
    }

    @Test
    @DisplayName("generateTokenFromUsername sinh token khac nhau cho user khac nhau")
    void tokensDifferPerUser() {
        String a = jwtUtils.generateTokenFromUsername("a");
        String b = jwtUtils.generateTokenFromUsername("b");
        assertNotNull(a);
        assertFalse(a.equals(b));
        assertEquals("b", jwtUtils.getUserNameFromJwtToken(b));
    }
}
