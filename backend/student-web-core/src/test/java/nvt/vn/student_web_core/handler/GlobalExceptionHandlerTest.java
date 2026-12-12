package nvt.vn.student_web_core.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("Sai tai khoan/mat khau -> 401 kem thong bao")
    void badCredentials_returns401() {
        ResponseEntity<Map<String, String>> res = handler.handleBadCredentials(new BadCredentialsException("bad"));
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
        assertTrue(res.getBody().get("message").contains("không hợp lệ"));
    }

    @Test
    @DisplayName("Validation that bai -> 400")
    void validationFailure_returns400() {
        ResponseEntity<Map<String, String>> res = handler.handleValidation(mock(MethodArgumentNotValidException.class));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertTrue(res.getBody().get("message").contains("tên đăng nhập"));
    }

    @Test
    @DisplayName("Dang nhap sai qua nhieu lan -> 429 kem Retry-After")
    void tooManyAttempts_returns429WithRetryAfter() {
        ResponseEntity<Map<String, Object>> res = handler.handleTooManyAttempts(new TooManyLoginAttemptsException(120L));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, res.getStatusCode());
        assertEquals("120", res.getHeaders().getFirst(HttpHeaders.RETRY_AFTER));
        assertEquals(429, res.getBody().get("status"));
        assertTrue(String.valueOf(res.getBody().get("message")).contains("2 phút"));
        assertEquals(120L, res.getBody().get("retryAfterSeconds"));
    }

    @Test
    @DisplayName("ResourceNotFoundException -> 404")
    void resourceNotFound_returns404() {
        ResponseEntity<Map<String, String>> res = handler.notFound(new ResourceNotFoundException("Khong co"));
        assertEquals(404, res.getStatusCode().value());
        assertEquals("Khong co", res.getBody().get("message"));
    }

    @Test
    @DisplayName("IllegalArgumentException -> 400 voi thong bao goc")
    void illegalArgument_returns400() {
        ResponseEntity<Map<String, String>> res = handler.illegalArgument(new IllegalArgumentException("Tieu de rong"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("Tieu de rong", res.getBody().get("message"));
    }

    @Test
    @DisplayName("NullPointerException co thong bao -> 500")
    void nullPointer_returns500() {
        ResponseEntity<Map<String, String>> res = handler.nullPointer(new NullPointerException("npe"));
        assertEquals(500, res.getStatusCode().value());
        assertEquals("npe", res.getBody().get("message"));
    }

    @Test
    @DisplayName("InvalidDataAccessApiUsageException -> 400")
    void invalidDataAccess_returns400() {
        ResponseEntity<Map<String, String>> res = handler.invalidDataAccess(new InvalidDataAccessApiUsageException("sai"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("sai", res.getBody().get("message"));
    }

    @Test
    @DisplayName("ForgotPasswordException day du -> status, header va cac truong bo sung")
    void forgotPassword_full() {
        ForgotPasswordException ex = new ForgotPasswordException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "otp", "Sai OTP")
                .retryAfter(30).requireResend().attemptsLeft(2);
        ResponseEntity<Map<String, Object>> res = handler.handleForgotPassword(ex);
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals("30", res.getHeaders().getFirst(HttpHeaders.RETRY_AFTER));
        Map<String, Object> body = res.getBody();
        assertEquals(400, body.get("status"));
        assertEquals("OTP_INVALID", body.get("code"));
        assertEquals("otp", body.get("field"));
        assertEquals("Sai OTP", body.get("message"));
        assertEquals(30L, body.get("retryAfterSeconds"));
        assertEquals(true, body.get("requireResend"));
        assertEquals(2, body.get("attemptsLeft"));
    }

    @Test
    @DisplayName("ForgotPasswordException toi thieu -> khong co truong tuy chon / header")
    void forgotPassword_minimal() {
        ResponseEntity<Map<String, Object>> res = handler.handleForgotPassword(
                new ForgotPasswordException(HttpStatus.NOT_FOUND, "NOT_FOUND", null, "Khong tim thay"));
        assertEquals(HttpStatus.NOT_FOUND, res.getStatusCode());
        assertNull(res.getHeaders().getFirst(HttpHeaders.RETRY_AFTER));
        assertFalse(res.getBody().containsKey("retryAfterSeconds"));
        assertFalse(res.getBody().containsKey("requireResend"));
        assertFalse(res.getBody().containsKey("attemptsLeft"));
    }

    @Test
    @DisplayName("Body JSON sai dinh dang -> 400")
    void unreadableBody_returns400() {
        ResponseEntity<Map<String, String>> res = handler.unreadable(mock(HttpMessageNotReadableException.class));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertTrue(res.getBody().get("message").contains("không hợp lệ"));
    }

    @Test
    @DisplayName("Loi khong mong doi -> 500 va khong lo thong tin noi bo")
    void unexpected_returns500() {
        ResponseEntity<Map<String, String>> res = handler.fallback(new RuntimeException("secret stack"));
        assertEquals(500, res.getStatusCode().value());
        assertFalse(res.getBody().get("message").contains("secret"));
    }
}
