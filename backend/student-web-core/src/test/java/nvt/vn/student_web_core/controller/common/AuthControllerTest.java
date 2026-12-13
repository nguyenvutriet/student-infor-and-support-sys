package nvt.vn.student_web_core.controller.common;

import nvt.vn.student_web_core.payload.AuthResult;
import nvt.vn.student_web_core.security.request.LoginRequest;
import nvt.vn.student_web_core.security.response.MessageResponse;
import nvt.vn.student_web_core.security.response.UserInfoResponse;
import nvt.vn.student_web_core.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController")
class AuthControllerTest {

    @Mock
    private AuthService authService;
    @InjectMocks
    private AuthController controller;

    @Test
    @DisplayName("POST /login thanh cong -> 200, Set-Cookie va body la thong tin user")
    void login_ok() {
        LoginRequest req = new LoginRequest();
        req.setUsername("sv001");
        req.setPassword("pw");
        UserInfoResponse info = new UserInfoResponse("sv001", "A", "a@x", "ROLE_STUDENT");
        ResponseCookie cookie = ResponseCookie.from("jwt", "tok").path("/api").httpOnly(true).build();
        when(authService.login(req)).thenReturn(new AuthResult(info, cookie));

        ResponseEntity<?> res = controller.authenticateUser(req);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(cookie.toString(), res.getHeaders().getFirst(HttpHeaders.SET_COOKIE));
        assertSame(info, res.getBody());
    }

    @Test
    @DisplayName("GET /user khi chua dang nhap (null) -> 401")
    void currentUser_null() {
        ResponseEntity<?> res = controller.currentUser(null);
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
        assertTrue(res.getBody() instanceof MessageResponse);
        verify(authService, never()).getCurrentUser(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("GET /user voi token anonymous -> 401")
    void currentUser_anonymous() {
        Authentication anon = new AnonymousAuthenticationToken("key", "anon",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        assertEquals(HttpStatus.UNAUTHORIZED, controller.currentUser(anon).getStatusCode());
    }

    @Test
    @DisplayName("GET /user voi Authentication chua xac thuc -> 401")
    void currentUser_notAuthenticated() {
        Authentication notAuth = new UsernamePasswordAuthenticationToken("sv001", "pw");
        assertEquals(HttpStatus.UNAUTHORIZED, controller.currentUser(notAuth).getStatusCode());
    }

    @Test
    @DisplayName("GET /user da dang nhap -> 200 kem thong tin user")
    void currentUser_ok() {
        Authentication auth = new UsernamePasswordAuthenticationToken("sv001", null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        UserInfoResponse info = new UserInfoResponse("sv001", "A", "a@x", "ROLE_STUDENT");
        when(authService.getCurrentUser(auth)).thenReturn(info);

        ResponseEntity<?> res = controller.currentUser(auth);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(info, res.getBody());
    }

    @Test
    @DisplayName("POST /logout -> 200, cookie bi xoa, thong bao thanh cong")
    void logout_ok() {
        ResponseCookie clean = ResponseCookie.from("jwt", "").maxAge(0).build();
        when(authService.logoutUser()).thenReturn(clean);

        ResponseEntity<?> res = controller.logout();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(clean.toString(), res.getHeaders().getFirst(HttpHeaders.SET_COOKIE));
        assertEquals("Log out successful!", ((MessageResponse) res.getBody()).getMessage());
    }
}
