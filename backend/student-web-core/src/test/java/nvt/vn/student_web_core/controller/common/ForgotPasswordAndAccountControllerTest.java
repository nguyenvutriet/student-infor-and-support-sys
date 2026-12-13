package nvt.vn.student_web_core.controller.common;

import nvt.vn.student_web_core.handler.ForgotPasswordException;
import nvt.vn.student_web_core.handler.ForgotPasswordExceptionHandler;
import nvt.vn.student_web_core.payload.ChangePasswordRequest;
import nvt.vn.student_web_core.payload.OtpSentResponse;
import nvt.vn.student_web_core.payload.RequestOtpRequest;
import nvt.vn.student_web_core.payload.ResetPasswordRequest;
import nvt.vn.student_web_core.payload.VerifyOtpRequest;
import nvt.vn.student_web_core.payload.VerifyOtpResponse;
import nvt.vn.student_web_core.security.response.MessageResponse;
import nvt.vn.student_web_core.service.AccountService;
import nvt.vn.student_web_core.service.ForgotPasswordService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ForgotPasswordController, AccountController, ForgotPasswordExceptionHandler")
class ForgotPasswordAndAccountControllerTest {

    @Mock
    private ForgotPasswordService forgotPasswordService;
    @Mock
    private AccountService accountService;

    @Test
    @DisplayName("POST /forgot-password/request va /resend -> 200 kem OtpSentResponse")
    void requestAndResend() {
        ForgotPasswordController controller = new ForgotPasswordController(forgotPasswordService);
        RequestOtpRequest req = new RequestOtpRequest("sv001", "a@x.vn");
        OtpSentResponse out = new OtpSentResponse("ok", "a***@x.vn", 300, 60);
        when(forgotPasswordService.requestOtp(req)).thenReturn(out);
        when(forgotPasswordService.resendOtp(req)).thenReturn(out);

        assertEquals(HttpStatus.OK, controller.request(req).getStatusCode());
        assertSame(out, controller.request(req).getBody());
        assertSame(out, controller.resend(req).getBody());
    }

    @Test
    @DisplayName("POST /forgot-password/verify-otp -> 200 kem resetToken")
    void verifyOtp() {
        ForgotPasswordController controller = new ForgotPasswordController(forgotPasswordService);
        VerifyOtpRequest req = new VerifyOtpRequest("sv001", "a@x.vn", "123456");
        VerifyOtpResponse out = new VerifyOtpResponse("ok", "tok", 600);
        when(forgotPasswordService.verifyOtp(req)).thenReturn(out);

        ResponseEntity<VerifyOtpResponse> res = controller.verifyOtp(req);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(out, res.getBody());
    }

    @Test
    @DisplayName("POST /forgot-password/reset -> 200 va thong bao thanh cong")
    void reset() {
        ForgotPasswordController controller = new ForgotPasswordController(forgotPasswordService);
        ResetPasswordRequest req = new ResetPasswordRequest("sv001", "tok", "Abcdef1!", "Abcdef1!");

        ResponseEntity<MessageResponse> res = controller.reset(req);

        verify(forgotPasswordService).resetPassword(req);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("Đổi mật khẩu thành công", res.getBody().getMessage());
    }

    @Test
    @DisplayName("POST /account/change-password -> 200 va thong bao thanh cong")
    void changePassword() {
        AccountController controller = new AccountController(accountService);
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setCurrentPassword("Old1234!");
        req.setNewPassword("New1234!");
        req.setConfirmPassword("New1234!");

        ResponseEntity<MessageResponse> res = controller.changePassword(req);

        verify(accountService).changePassword(req);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("Đổi mật khẩu thành công", res.getBody().getMessage());
    }

    @Test
    @DisplayName("ForgotPasswordExceptionHandler: day du truong + header Retry-After")
    void handler_full() {
        ForgotPasswordException ex = new ForgotPasswordException(HttpStatus.TOO_MANY_REQUESTS, "RESEND_TOO_SOON", "otp", "Cho")
                .retryAfter(30).requireResend().attemptsLeft(2);

        ResponseEntity<Map<String, Object>> res = new ForgotPasswordExceptionHandler().handle(ex);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, res.getStatusCode());
        assertEquals("30", res.getHeaders().getFirst(HttpHeaders.RETRY_AFTER));
        Map<String, Object> body = res.getBody();
        assertEquals(429, body.get("status"));
        assertEquals("RESEND_TOO_SOON", body.get("code"));
        assertEquals("Cho", body.get("message"));
        assertEquals("otp", body.get("field"));
        assertEquals(30L, body.get("retryAfterSeconds"));
        assertEquals(true, body.get("requireResend"));
        assertEquals(2, body.get("attemptsLeft"));
    }

    @Test
    @DisplayName("ForgotPasswordExceptionHandler: loi toi thieu chi co status/code/message")
    void handler_minimal() {
        ForgotPasswordException ex = new ForgotPasswordException(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", null, "Bi khoa");

        ResponseEntity<Map<String, Object>> res = new ForgotPasswordExceptionHandler().handle(ex);

        assertNull(res.getHeaders().getFirst(HttpHeaders.RETRY_AFTER));
        assertEquals(3, res.getBody().size());
        assertFalse(res.getBody().containsKey("field"));
        assertTrue(res.getBody().containsKey("code"));
    }
}
