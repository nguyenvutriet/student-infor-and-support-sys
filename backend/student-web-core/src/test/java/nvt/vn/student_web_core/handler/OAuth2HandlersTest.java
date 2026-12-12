package nvt.vn.student_web_core.handler;

import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.security.jwt.JwtUtils;
import nvt.vn.student_web_core.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("OAuth2 (Google) success / failure handler")
class OAuth2HandlersTest {

    private static final String FRONT = "http://localhost:5173";

    @Mock
    private UserService userService;
    @Mock
    private JwtUtils jwtUtils;
    @InjectMocks
    private OAuth2SuccessHandler success;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(success, "frontendUrl", FRONT + "//");
        ReflectionTestUtils.setField(success, "allowedEmailDomains", "");
        request = new MockHttpServletRequest();
        session = new MockHttpSession();
        request.setSession(session);
        response = new MockHttpServletResponse();
    }

    private Authentication googleAuth(String email, Boolean verified) {
        OAuth2User principal = mock(OAuth2User.class);
        when(principal.<String>getAttribute("email")).thenReturn(email);
        when(principal.<Boolean>getAttribute("email_verified")).thenReturn(verified);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(principal);
        return auth;
    }

    private static Student student(AccountStatus status) {
        Student s = new Student();
        s.setUserId("sv001");
        s.setEmail("sv001@school.edu.vn");
        s.setFullName("A");
        s.setStatus(status);
        return s;
    }

    @Test
    @DisplayName("Thanh cong: gan cookie JWT, chuyen ve /oauth2/redirect, huy session")
    void success_ok() throws Exception {
        User user = student(AccountStatus.ACTIVE);
        when(userService.getUserByEmail("sv001@school.edu.vn")).thenReturn(Optional.of(user));
        when(jwtUtils.generateJwtCookie(any())).thenReturn(ResponseCookie.from("jwt", "tok").build());

        success.onAuthenticationSuccess(request, response, googleAuth("  sv001@school.edu.vn ", true));

        assertEquals(FRONT + "/oauth2/redirect", response.getRedirectedUrl());
        assertTrue(response.getHeader("Set-Cookie").contains("jwt=tok"));
        assertTrue(session.isInvalid());
    }

    @Test
    @DisplayName("Email chua xac minh -> email_not_verified")
    void success_emailNotVerified() throws Exception {
        success.onAuthenticationSuccess(request, response, googleAuth("a@x.vn", false));
        assertEquals(FRONT + "/login?error=email_not_verified", response.getRedirectedUrl());
        assertNull(response.getHeader("Set-Cookie"));
    }

    @Test
    @DisplayName("Thieu email hoac thieu co verified -> email_not_verified")
    void success_missingEmailOrFlag() throws Exception {
        success.onAuthenticationSuccess(request, response, googleAuth(null, true));
        assertEquals(FRONT + "/login?error=email_not_verified", response.getRedirectedUrl());

        MockHttpServletResponse r2 = new MockHttpServletResponse();
        success.onAuthenticationSuccess(request, r2, googleAuth("a@x.vn", null));
        assertEquals(FRONT + "/login?error=email_not_verified", r2.getRedirectedUrl());
    }

    @Test
    @DisplayName("Gioi han ten mien: tu choi mien khac, chap nhan mien duoc phep (co/khong dau @)")
    void success_domainRestriction() throws Exception {
        ReflectionTestUtils.setField(success, "allowedEmailDomains", " school.edu.vn , @other.vn ");

        success.onAuthenticationSuccess(request, response, googleAuth("a@gmail.com", true));
        assertEquals(FRONT + "/login?error=domain_not_allowed", response.getRedirectedUrl());

        when(userService.getUserByEmail("A@OTHER.vn")).thenReturn(Optional.of(student(AccountStatus.ACTIVE)));
        when(jwtUtils.generateJwtCookie(any())).thenReturn(ResponseCookie.from("jwt", "t").build());
        MockHttpServletResponse r2 = new MockHttpServletResponse();
        success.onAuthenticationSuccess(request, r2, googleAuth("A@OTHER.vn", true));
        assertEquals(FRONT + "/oauth2/redirect", r2.getRedirectedUrl());
    }

    @Test
    @DisplayName("Email chua co tai khoan -> account_not_found")
    void success_accountNotFound() throws Exception {
        when(userService.getUserByEmail("a@x.vn")).thenReturn(Optional.empty());
        success.onAuthenticationSuccess(request, response, googleAuth("a@x.vn", true));
        assertEquals(FRONT + "/login?error=account_not_found", response.getRedirectedUrl());
    }

    @Test
    @DisplayName("Tai khoan bi khoa -> account_locked, khong cap cookie")
    void success_accountLocked() throws Exception {
        when(userService.getUserByEmail("a@x.vn")).thenReturn(Optional.of(student(AccountStatus.LOCKED)));
        success.onAuthenticationSuccess(request, response, googleAuth("a@x.vn", true));
        assertEquals(FRONT + "/login?error=account_locked", response.getRedirectedUrl());
        assertNull(response.getHeader("Set-Cookie"));
    }

    @Test
    @DisplayName("Loi bat ngo (principal khong phai OAuth2User) -> oauth_failed")
    void success_unexpectedError() throws Exception {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn("khong-phai-oauth2-user");

        success.onAuthenticationSuccess(request, response, auth);

        assertEquals(FRONT + "/login?error=oauth_failed", response.getRedirectedUrl());
        assertTrue(session.isInvalid());
    }

    @Test
    @DisplayName("Khong co session van khong loi")
    void success_noSession() throws Exception {
        MockHttpServletRequest noSession = new MockHttpServletRequest();
        success.onAuthenticationSuccess(noSession, response, googleAuth("a@x.vn", false));
        assertNotNull(response.getRedirectedUrl());
    }

    @Test
    @DisplayName("OAuth2FailureHandler: nguoi dung tu choi -> access_denied")
    void failure_accessDenied() throws Exception {
        OAuth2FailureHandler failure = new OAuth2FailureHandler();
        ReflectionTestUtils.setField(failure, "frontendUrl", FRONT + "/");
        request.setParameter("error", "access_denied");

        failure.onAuthenticationFailure(request, response, new BadCredentialsException("denied"));

        assertEquals(FRONT + "/login?error=access_denied", response.getRedirectedUrl());
    }

    @Test
    @DisplayName("OAuth2FailureHandler: loi khac -> oauth_failed")
    void failure_other() throws Exception {
        OAuth2FailureHandler failure = new OAuth2FailureHandler();
        ReflectionTestUtils.setField(failure, "frontendUrl", FRONT);

        failure.onAuthenticationFailure(request, response, new BadCredentialsException("boom"));

        assertEquals(FRONT + "/login?error=oauth_failed", response.getRedirectedUrl());
    }
}
