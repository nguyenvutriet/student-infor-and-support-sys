package nvt.vn.student_web_core.payload;

import nvt.vn.student_web_core.security.request.LoginRequest;
import nvt.vn.student_web_core.security.response.MessageResponse;
import nvt.vn.student_web_core.security.response.UserInfoResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("Payload dang nhap")
class SecurityPayloadTest {

    @Test
    @DisplayName("UserInfoResponse 4 tham so khong co jwtToken")
    void userInfo_fourArgs() {
        UserInfoResponse r = new UserInfoResponse("u", "Ten", "e@x", "ROLE_STAFF");
        assertEquals("u", r.getUserId());
        assertEquals("Ten", r.getFullName());
        assertEquals("e@x", r.getEmail());
        assertEquals("ROLE_STAFF", r.getRole());
        assertNull(r.getJwtToken());
    }

    @Test
    @DisplayName("UserInfoResponse day du + setter + equals")
    void userInfo_allArgsAndSetters() {
        UserInfoResponse a = new UserInfoResponse("u", "Ten", "e@x", "tok", "ROLE_ADMIN");
        UserInfoResponse b = new UserInfoResponse();
        b.setUserId("u");
        b.setFullName("Ten");
        b.setEmail("e@x");
        b.setJwtToken("tok");
        b.setRole("ROLE_ADMIN");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    @DisplayName("LoginRequest va MessageResponse")
    void simpleBeans() {
        LoginRequest l = new LoginRequest();
        l.setUsername("sv001");
        l.setPassword("pw");
        assertEquals("sv001", l.getUsername());
        assertEquals("pw", l.getPassword());

        MessageResponse m = new MessageResponse("ok");
        assertEquals("ok", m.getMessage());
        m.setMessage("moi");
        assertEquals("moi", m.getMessage());
        assertNull(new MessageResponse().getMessage());
    }

    @Test
    @DisplayName("AuthResult giu response va cookie")
    void authResult() {
        UserInfoResponse info = new UserInfoResponse("u", "T", "e", "r");
        ResponseCookie cookie = ResponseCookie.from("jwt", "v").build();
        AuthResult r = new AuthResult(info, cookie);
        assertSame(info, r.getResponse());
        assertSame(cookie, r.getJwtCookie());
    }
}
