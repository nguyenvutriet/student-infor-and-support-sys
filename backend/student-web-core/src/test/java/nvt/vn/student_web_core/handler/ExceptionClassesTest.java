package nvt.vn.student_web_core.handler;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionClassesTest {

    @Test
    @DisplayName("TooManyLoginAttemptsException giu thoi gian cho va doi so giay thanh phut (lam tron len)")
    void tooManyAttempts_keepsData() {
        TooManyLoginAttemptsException ex = new TooManyLoginAttemptsException(300L);
        assertEquals(300L, ex.getRetryAfterSeconds());
        assertTrue(ex.getMessage().contains("5 phút"));
        assertTrue(ex.getMessage().contains("sai quá 5 lần"));
        assertTrue(new TooManyLoginAttemptsException(61L).getMessage().contains("2 phút"));
        assertTrue(new TooManyLoginAttemptsException(1L).getMessage().contains("1 phút"));
    }

    @Test
    @DisplayName("ForgotPasswordException: gia tri mac dinh")
    void forgotPassword_defaults() {
        ForgotPasswordException ex = new ForgotPasswordException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "otp", "Sai OTP");
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("OTP_INVALID", ex.getCode());
        assertEquals("otp", ex.getField());
        assertEquals("Sai OTP", ex.getMessage());
        assertNull(ex.getRetryAfterSeconds());
        assertNull(ex.getAttemptsLeft());
        assertFalse(ex.isRequireResend());
    }

    @Test
    @DisplayName("ForgotPasswordException: builder-style setters")
    void forgotPassword_fluentSetters() {
        ForgotPasswordException ex = new ForgotPasswordException(HttpStatus.TOO_MANY_REQUESTS, "RESEND", null, "Cho")
                .retryAfter(30)
                .requireResend()
                .attemptsLeft(2);
        assertEquals(30L, ex.getRetryAfterSeconds());
        assertTrue(ex.isRequireResend());
        assertEquals(2, ex.getAttemptsLeft());
    }
}
