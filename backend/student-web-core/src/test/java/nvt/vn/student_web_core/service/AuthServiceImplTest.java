package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.handler.TooManyLoginAttemptsException;
import nvt.vn.student_web_core.payload.AuthResult;
import nvt.vn.student_web_core.repository.UserRepo;
import nvt.vn.student_web_core.security.jwt.JwtUtils;
import nvt.vn.student_web_core.security.request.LoginRequest;
import nvt.vn.student_web_core.security.response.UserInfoResponse;
import nvt.vn.student_web_core.security.services.UserDetailsImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AuthServiceImpl - dang nhap / dang xuat / lay user hien tai")
class AuthServiceImplTest {

    @Mock
    private JwtUtils jwtUtils;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepo userRepo;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ModelMapper modelMapper;

    private LoginAttemptService loginAttemptService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        loginAttemptService = new LoginAttemptService();
        authService = new AuthServiceImpl(jwtUtils, authenticationManager, userRepo, passwordEncoder,
                modelMapper, loginAttemptService);
        ReflectionTestUtils.setField(authService, "exposeJwt", false);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static LoginRequest request(String username, String password) {
        LoginRequest r = new LoginRequest();
        r.setUsername(username);
        r.setPassword(password);
        return r;
    }

    private static UserDetailsImpl details(String role) {
        List<SimpleGrantedAuthority> authorities = role == null
                ? List.of() : List.of(new SimpleGrantedAuthority(role));
        return new UserDetailsImpl("sv001", "Nguyen Van A", "a@school.edu.vn", "hashed", authorities, true);
    }

    private Authentication stubSuccessfulLogin(UserDetailsImpl details, ResponseCookie cookie) {
        Authentication auth = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(auth);
        when(jwtUtils.generateJwtCookie(any(UserDetailsImpl.class))).thenReturn(cookie);
        return auth;
    }

    @Test
    @DisplayName("Dang nhap dung: tra ve thong tin user + cookie, dat SecurityContext")
    void login_success() {
        ResponseCookie cookie = ResponseCookie.from("jwt", "tok").build();
        Authentication auth = stubSuccessfulLogin(details("ROLE_STUDENT"), cookie);

        AuthResult result = authService.login(request("  SV001 ", "pw"));

        UserInfoResponse info = result.getResponse();
        assertEquals("sv001", info.getUserId());
        assertEquals("Nguyen Van A", info.getFullName());
        assertEquals("a@school.edu.vn", info.getEmail());
        assertEquals("ROLE_STUDENT", info.getRole());
        assertNull(info.getJwtToken());
        assertSame(cookie, result.getJwtCookie());
        assertSame(auth, SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("Username goc (chua trim) duoc truyen cho AuthenticationManager")
    void login_passesCredentialsToManager() {
        stubSuccessfulLogin(details("ROLE_STUDENT"), ResponseCookie.from("jwt", "t").build());

        authService.login(request("sv001", "secret"));

        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertEquals("sv001", captor.getValue().getPrincipal());
        assertEquals("secret", captor.getValue().getCredentials());
    }

    @Test
    @DisplayName("exposeJwt = true: token duoc tra ve trong body")
    void login_exposeJwt() {
        ReflectionTestUtils.setField(authService, "exposeJwt", true);
        ResponseCookie cookie = ResponseCookie.from("jwt", "tok").build();
        stubSuccessfulLogin(details("ROLE_ADMIN"), cookie);

        AuthResult result = authService.login(request("sv001", "pw"));

        assertEquals(cookie.toString(), result.getResponse().getJwtToken());
        assertEquals("ROLE_ADMIN", result.getResponse().getRole());
    }

    @Test
    @DisplayName("Khong co quyen nao -> role rong")
    void login_noAuthorities() {
        stubSuccessfulLogin(details(null), ResponseCookie.from("jwt", "t").build());
        assertEquals("", authService.login(request("sv001", "pw")).getResponse().getRole());
    }

    @Test
    @DisplayName("Sai mat khau -> BadCredentialsException (chua bi khoa)")
    void login_badCredentials() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request("sv001", "x")));
        assertTrue(!loginAttemptService.isBlocked("sv001"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("Sai lan thu 5 -> TooManyLoginAttemptsException; lan 6 bi chan ngay, khong goi manager")
    void login_lockoutAfterFiveFailures() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad"));

        for (int i = 0; i < 4; i++) {
            assertThrows(BadCredentialsException.class, () -> authService.login(request("sv001", "x")));
        }
        TooManyLoginAttemptsException ex = assertThrows(TooManyLoginAttemptsException.class,
                () -> authService.login(request("sv001", "x")));
        assertTrue(ex.getRetryAfterSeconds() > 0);

        assertThrows(TooManyLoginAttemptsException.class, () -> authService.login(request("sv001", "dung")));
        verify(authenticationManager, times(5)).authenticate(any(Authentication.class));
    }

    @Test
    @DisplayName("Khoa tinh theo username chuan hoa (khong phan biet hoa thuong, trim)")
    void login_lockoutIsCaseInsensitive() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad"));
        String[] variants = {"SV001", " sv001", "Sv001 ", "sv001", "sV001"};
        for (int i = 0; i < 4; i++) {
            String u = variants[i];
            assertThrows(BadCredentialsException.class, () -> authService.login(request(u, "x")));
        }
        assertThrows(TooManyLoginAttemptsException.class, () -> authService.login(request(variants[4], "x")));
    }

    @Test
    @DisplayName("Dang nhap thanh cong dat lai bo dem sai")
    void login_successResetsFailures() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad"));
        for (int i = 0; i < 3; i++) {
            assertThrows(BadCredentialsException.class, () -> authService.login(request("sv001", "x")));
        }
        stubSuccessfulLogin(details("ROLE_STUDENT"), ResponseCookie.from("jwt", "t").build());
        authService.login(request("sv001", "dung"));

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad"));
        for (int i = 0; i < 4; i++) {
            assertThrows(BadCredentialsException.class, () -> authService.login(request("sv001", "x")));
        }
    }

    @Test
    @DisplayName("getCurrentUser tra ve thong tin tu Authentication (khong co token)")
    void getCurrentUser() {
        UserDetailsImpl d = details("ROLE_STAFF");
        Authentication auth = new UsernamePasswordAuthenticationToken(d, null, d.getAuthorities());

        UserInfoResponse r = authService.getCurrentUser(auth);

        assertEquals("sv001", r.getUserId());
        assertEquals("ROLE_STAFF", r.getRole());
        assertNull(r.getJwtToken());
    }

    @Test
    @DisplayName("getCurrentUser khong co quyen -> role rong")
    void getCurrentUser_noRole() {
        UserDetailsImpl d = details(null);
        Authentication auth = new UsernamePasswordAuthenticationToken(d, null, d.getAuthorities());
        assertEquals("", authService.getCurrentUser(auth).getRole());
    }

    @Test
    @DisplayName("logoutUser tra ve cookie xoa tu JwtUtils")
    void logout() {
        ResponseCookie clean = ResponseCookie.from("jwt", "").maxAge(0).build();
        when(jwtUtils.getCleanJwtCookie()).thenReturn(clean);
        assertSame(clean, authService.logoutUser());
    }
}
