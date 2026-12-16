package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.handler.ForgotPasswordException;
import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.payload.OtpSentResponse;
import nvt.vn.student_web_core.payload.RequestOtpRequest;
import nvt.vn.student_web_core.payload.ResetPasswordRequest;
import nvt.vn.student_web_core.payload.VerifyOtpRequest;
import nvt.vn.student_web_core.payload.VerifyOtpResponse;
import nvt.vn.student_web_core.repository.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ForgotPasswordService - quen mat khau bang OTP qua email")
class ForgotPasswordServiceTest {

    private static final String USER = "sv001";
    private static final String EMAIL = "sv001@school.edu.vn";
    private static final String STRONG = "Abcdef1!";

    @Mock
    private UserRepo userRepo;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private OtpMailService otpMailService;

    private ForgotPasswordService service;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new ForgotPasswordService(userRepo, passwordEncoder, otpMailService);
        ReflectionTestUtils.setField(service, "otpTtlMinutes", 5L);
        ReflectionTestUtils.setField(service, "resendCooldownSeconds", 60L);
        ReflectionTestUtils.setField(service, "maxOtpAttempts", 3);
        ReflectionTestUtils.setField(service, "resetTokenTtlMinutes", 10L);

        student = new Student();
        student.setUserId(USER);
        student.setFullName("Nguyen Van A");
        student.setEmail(EMAIL);
        student.setStatus(AccountStatus.ACTIVE);
        when(userRepo.findById(USER)).thenReturn(Optional.of(student));
        when(passwordEncoder.encode(STRONG)).thenReturn("HASHED");
    }

    /* ---------------- helpers ---------------- */

    private static RequestOtpRequest req(String u, String e) {
        return new RequestOtpRequest(u, e);
    }

    private String requestAndCaptureOtp() {
        service.requestOtp(req(USER, EMAIL));
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(otpMailService, atLeastOnce()).sendOtp(anyString(), any(), otp.capture(), anyLong());
        return otp.getValue();
    }

    private String verifiedToken() {
        String otp = requestAndCaptureOtp();
        return service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, otp)).resetToken();
    }

    @SuppressWarnings("unchecked")
    private Object session(String key) {
        Map<String, Object> sessions = (Map<String, Object>) ReflectionTestUtils.getField(service, "sessions");
        return sessions.get(key);
    }

    @SuppressWarnings("unchecked")
    private int sessionCount() {
        return ((Map<String, Object>) ReflectionTestUtils.getField(service, "sessions")).size();
    }

    private static ForgotPasswordException fails(Runnable r) {
        return assertThrows(ForgotPasswordException.class, r::run);
    }

    private static void assertError(ForgotPasswordException ex, HttpStatus status, String code, String field) {
        assertEquals(status, ex.getStatus());
        assertEquals(code, ex.getCode());
        assertEquals(field, ex.getField());
    }

    /* ---------------- requestOtp ---------------- */

    @Test
    @DisplayName("requestOtp thanh cong: gui mail OTP 6 so, tra ve email che mot phan + thoi han")
    void requestOtp_success() {
        OtpSentResponse res = service.requestOtp(req(USER, EMAIL));

        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(otpMailService).sendOtp(eq(EMAIL), eq("Nguyen Van A"), otp.capture(), eq(5L));
        assertTrue(otp.getValue().matches("\\d{6}"));
        assertEquals("sv***@school.edu.vn", res.maskedEmail());
        assertTrue(res.expiresInSeconds() > 295 && res.expiresInSeconds() <= 300);
        assertTrue(res.resendAfterSeconds() > 55 && res.resendAfterSeconds() <= 60);
        assertEquals("Mã OTP đã được gửi đến email của bạn", res.message());
    }

    @Test
    @DisplayName("Thieu ten tai khoan / email -> FIELD_REQUIRED")
    void requestOtp_requiredFields() {
        assertError(fails(() -> service.requestOtp(req(null, EMAIL))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "username");
        assertError(fails(() -> service.requestOtp(req("  ", EMAIL))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "username");
        assertError(fails(() -> service.requestOtp(req(USER, null))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "email");
        assertError(fails(() -> service.requestOtp(req(USER, ""))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "email");
        verify(otpMailService, never()).sendOtp(anyString(), any(), anyString(), anyLong());
    }

    @Test
    @DisplayName("Ten tai khoan khong ton tai -> USERNAME_NOT_FOUND")
    void requestOtp_unknownUser() {
        when(userRepo.findById("ghost")).thenReturn(Optional.empty());
        ForgotPasswordException ex = fails(() -> service.requestOtp(req("ghost", EMAIL)));
        assertError(ex, HttpStatus.BAD_REQUEST, "USERNAME_NOT_FOUND", "username");
        assertEquals(ForgotPasswordService.MSG_USERNAME_WRONG, ex.getMessage());
    }

    @Test
    @DisplayName("Email khong khop (hoac tai khoan khong co email) -> EMAIL_MISMATCH")
    void requestOtp_emailMismatch() {
        ForgotPasswordException ex = fails(() -> service.requestOtp(req(USER, "khac@school.edu.vn")));
        assertError(ex, HttpStatus.BAD_REQUEST, "EMAIL_MISMATCH", "email");
        assertEquals(ForgotPasswordService.MSG_EMAIL_WRONG, ex.getMessage());

        student.setEmail(null);
        assertError(fails(() -> service.requestOtp(req(USER, EMAIL))), HttpStatus.BAD_REQUEST, "EMAIL_MISMATCH", "email");
    }

    @Test
    @DisplayName("So sanh email khong phan biet hoa thuong va bo khoang trang")
    void requestOtp_emailCaseInsensitive() {
        service.requestOtp(req("  " + USER + " ", "  SV001@SCHOOL.EDU.VN "));
        verify(otpMailService).sendOtp(eq(EMAIL), anyString(), anyString(), anyLong());
    }

    @Test
    @DisplayName("Tai khoan bi khoa -> 403 ACCOUNT_LOCKED")
    void requestOtp_lockedAccount() {
        student.setStatus(AccountStatus.LOCKED);
        ForgotPasswordException ex = fails(() -> service.requestOtp(req(USER, EMAIL)));
        assertError(ex, HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", null);
    }

    @Test
    @DisplayName("Yeu cau lien tiep trong thoi gian cho: khong gui lai mail")
    void requestOtp_withinCooldownDoesNotResend() {
        service.requestOtp(req(USER, EMAIL));
        OtpSentResponse again = service.requestOtp(req(USER, EMAIL));

        verify(otpMailService, times(1)).sendOtp(anyString(), any(), anyString(), anyLong());
        assertTrue(again.message().contains("đã được gửi trước đó"));
    }

    @Test
    @DisplayName("Gui mail that bai: nem loi va xoa phien (khong de lai OTP khong ai nhan duoc)")
    void requestOtp_mailFailureRollsBackSession() {
        doThrow(new ForgotPasswordException(HttpStatus.SERVICE_UNAVAILABLE, "MAIL_SEND_FAILED", null, "loi mail"))
                .when(otpMailService).sendOtp(anyString(), any(), anyString(), anyLong());

        ForgotPasswordException ex = fails(() -> service.requestOtp(req(USER, EMAIL)));

        assertEquals("MAIL_SEND_FAILED", ex.getCode());
        assertEquals(0, sessionCount());
    }

    @Test
    @DisplayName("Gui mail that bai khi da co phien cu: phuc hoi phien cu")
    void requestOtp_mailFailureRestoresPreviousSession() {
        service.requestOtp(req(USER, EMAIL));
        ReflectionTestUtils.setField(service, "resendCooldownSeconds", 0L);
        Object previous = session(USER);
        doThrow(new ForgotPasswordException(HttpStatus.SERVICE_UNAVAILABLE, "MAIL_SEND_FAILED", null, "loi mail"))
                .when(otpMailService).sendOtp(anyString(), any(), anyString(), anyLong());

        fails(() -> service.requestOtp(req(USER, EMAIL)));

        assertTrue(previous == session(USER));
    }

    /* ---------------- resendOtp ---------------- */

    @Test
    @DisplayName("resendOtp trong thoi gian cho -> 429 RESEND_TOO_SOON kem so giay")
    void resend_tooSoon() {
        service.requestOtp(req(USER, EMAIL));

        ForgotPasswordException ex = fails(() -> service.resendOtp(req(USER, EMAIL)));

        assertError(ex, HttpStatus.TOO_MANY_REQUESTS, "RESEND_TOO_SOON", null);
        assertNotNull(ex.getRetryAfterSeconds());
        assertTrue(ex.getRetryAfterSeconds() > 0 && ex.getRetryAfterSeconds() <= 60);
        assertTrue(ex.getMessage().contains("giây"));
    }

    @Test
    @DisplayName("resendOtp khi chua co phien hoac da het thoi gian cho -> gui OTP moi")
    void resend_allowed() {
        OtpSentResponse first = service.resendOtp(req(USER, EMAIL));
        assertNotNull(first);
        ReflectionTestUtils.setField(service, "resendCooldownSeconds", 0L);
        service.resendOtp(req(USER, EMAIL));
        verify(otpMailService, times(2)).sendOtp(anyString(), any(), anyString(), anyLong());
    }

    @Test
    @DisplayName("resendOtp van kiem tra tai khoan")
    void resend_validatesAccount() {
        assertError(fails(() -> service.resendOtp(req(USER, "sai@x.vn"))), HttpStatus.BAD_REQUEST, "EMAIL_MISMATCH", "email");
    }

    /* ---------------- verifyOtp ---------------- */

    @Test
    @DisplayName("verifyOtp thieu truong -> FIELD_REQUIRED")
    void verify_requiredFields() {
        assertError(fails(() -> service.verifyOtp(new VerifyOtpRequest(null, EMAIL, "123456"))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "username");
        assertError(fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, " ", "123456"))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "email");
        assertError(fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, null))), HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "otp");
    }

    @Test
    @DisplayName("Chua yeu cau OTP hoac email khac voi luc yeu cau -> OTP_EXPIRED (410, yeu cau gui lai)")
    void verify_noSessionOrDifferentEmail() {
        ForgotPasswordException none = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, "123456")));
        assertError(none, HttpStatus.GONE, "OTP_EXPIRED", "otp");
        assertTrue(none.isRequireResend());

        service.requestOtp(req(USER, EMAIL));
        ForgotPasswordException other = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, "khac@x.vn", "123456")));
        assertEquals("OTP_EXPIRED", other.getCode());
    }

    @Test
    @DisplayName("OTP dung: tra ve resetToken, han 10 phut")
    void verify_success() {
        String otp = requestAndCaptureOtp();

        VerifyOtpResponse res = service.verifyOtp(new VerifyOtpRequest(" SV001 ", EMAIL.toUpperCase(), " " + otp + " "));

        assertEquals("Xác minh thành công", res.message());
        assertTrue(res.resetToken().length() >= 40);
        assertEquals(600L, res.expiresInSeconds());
    }

    @Test
    @DisplayName("OTP chi dung duoc 1 lan")
    void verify_singleUse() {
        String otp = requestAndCaptureOtp();
        service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, otp));

        ForgotPasswordException ex = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, otp)));
        assertEquals("OTP_EXPIRED", ex.getCode());
    }

    @Test
    @DisplayName("OTP sai dinh dang -> OTP_FORMAT va khong tinh vao so lan thu")
    void verify_badFormat() {
        requestAndCaptureOtp();
        ForgotPasswordException ex = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, "12ab")));
        assertError(ex, HttpStatus.BAD_REQUEST, "OTP_FORMAT", "otp");

        ForgotPasswordException wrong = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, "000000x")));
        assertEquals("OTP_FORMAT", wrong.getCode());
    }

    @Test
    @DisplayName("OTP sai: bao con bao nhieu lan; het luot -> 429 OTP_ATTEMPTS_EXCEEDED va khoa ca OTP dung")
    void verify_attemptsExceeded() {
        String otp = requestAndCaptureOtp();
        String wrong = otp.equals("000000") ? "111111" : "000000";

        ForgotPasswordException first = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, wrong)));
        assertError(first, HttpStatus.BAD_REQUEST, "OTP_INVALID", "otp");
        assertEquals(2, first.getAttemptsLeft());
        assertEquals(1, fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, wrong))).getAttemptsLeft());

        ForgotPasswordException last = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, wrong)));
        assertError(last, HttpStatus.TOO_MANY_REQUESTS, "OTP_ATTEMPTS_EXCEEDED", "otp");
        assertTrue(last.isRequireResend());

        ForgotPasswordException afterwards = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, otp)));
        assertEquals("OTP_ATTEMPTS_EXCEEDED", afterwards.getCode());
    }

    @Test
    @DisplayName("OTP het han -> OTP_EXPIRED")
    void verify_expired() {
        String otp = requestAndCaptureOtp();
        ReflectionTestUtils.setField(session(USER), "otpExpiresAt", Instant.now().minusSeconds(5));

        ForgotPasswordException ex = fails(() -> service.verifyOtp(new VerifyOtpRequest(USER, EMAIL, otp)));

        assertError(ex, HttpStatus.GONE, "OTP_EXPIRED", "otp");
        assertTrue(ex.isRequireResend());
    }

    /* ---------------- resetPassword ---------------- */

    @Test
    @DisplayName("Dat lai mat khau thanh cong: ma hoa, luu va xoa phien")
    void reset_success() {
        String token = verifiedToken();

        service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, STRONG));

        assertEquals("HASHED", student.getPassword());
        verify(userRepo).save(student);
        assertEquals(0, sessionCount());
        ForgotPasswordException again = fails(() ->
                service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, STRONG)));
        assertEquals("RESET_SESSION_EXPIRED", again.getCode());
    }

    @Test
    @DisplayName("Thieu ten tai khoan -> FIELD_REQUIRED; khong co phien / token sai / token null -> 410")
    void reset_sessionProblems() {
        assertError(fails(() -> service.resetPassword(new ResetPasswordRequest(null, "t", STRONG, STRONG))),
                HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "username");

        ForgotPasswordException none = fails(() -> service.resetPassword(new ResetPasswordRequest(USER, "t", STRONG, STRONG)));
        assertError(none, HttpStatus.GONE, "RESET_SESSION_EXPIRED", null);

        verifiedToken();
        assertEquals("RESET_SESSION_EXPIRED",
                fails(() -> service.resetPassword(new ResetPasswordRequest(USER, "token-sai", STRONG, STRONG))).getCode());
        assertEquals("RESET_SESSION_EXPIRED",
                fails(() -> service.resetPassword(new ResetPasswordRequest(USER, null, STRONG, STRONG))).getCode());
        verify(userRepo, never()).save(any());
    }

    @Test
    @DisplayName("Chua xac minh OTP (khong co resetToken) -> khong dat lai duoc")
    void reset_withoutVerifying() {
        requestAndCaptureOtp();
        ForgotPasswordException ex = fails(() -> service.resetPassword(new ResetPasswordRequest(USER, "x", STRONG, STRONG)));
        assertEquals("RESET_SESSION_EXPIRED", ex.getCode());
    }

    @Test
    @DisplayName("resetToken het han -> 410")
    void reset_tokenExpired() {
        String token = verifiedToken();
        ReflectionTestUtils.setField(session(USER), "resetTokenExpiresAt", Instant.now().minusSeconds(1));
        ForgotPasswordException ex = fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, STRONG)));
        assertEquals("RESET_SESSION_EXPIRED", ex.getCode());
    }

    @Test
    @DisplayName("Thieu mat khau moi / xac nhan -> FIELD_REQUIRED")
    void reset_requiredPasswords() {
        String token = verifiedToken();
        assertError(fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, null, STRONG))),
                HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "newPassword");
        assertError(fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, " "))),
                HttpStatus.BAD_REQUEST, "FIELD_REQUIRED", "confirmPassword");
    }

    @Test
    @DisplayName("Mat khau yeu (thieu hoa/thuong/so/ky tu dac biet/do dai) -> PASSWORD_WEAK")
    void reset_weakPasswords() {
        String token = verifiedToken();
        for (String weak : new String[]{"abcdef1!", "ABCDEF1!", "Abcdefg!", "Abcdefg1", "Ab1!"}) {
            ForgotPasswordException ex = fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, weak, weak)));
            assertError(ex, HttpStatus.BAD_REQUEST, "PASSWORD_WEAK", "newPassword");
            assertEquals(ForgotPasswordService.MSG_PASSWORD_RULE, ex.getMessage());
        }
        verify(userRepo, never()).save(any());
    }

    @Test
    @DisplayName("Xac nhan khong khop -> PASSWORD_MISMATCH")
    void reset_mismatch() {
        String token = verifiedToken();
        ForgotPasswordException ex = fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, "Khac1234!")));
        assertError(ex, HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "confirmPassword");
    }

    @Test
    @DisplayName("Tai khoan bi xoa hoac bi khoa giua chung -> loi tuong ung")
    void reset_userChangedMeanwhile() {
        String token = verifiedToken();

        student.setStatus(AccountStatus.LOCKED);
        assertError(fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, STRONG))),
                HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", null);

        when(userRepo.findById(USER)).thenReturn(Optional.empty());
        assertError(fails(() -> service.resetPassword(new ResetPasswordRequest(USER, token, STRONG, STRONG))),
                HttpStatus.BAD_REQUEST, "USERNAME_NOT_FOUND", "username");
        verify(userRepo, never()).save(any());
    }

    /* ---------------- tien ich ---------------- */

    @Test
    @DisplayName("maskEmail: giu 2 ky tu dau, che phan con lai cua ten")
    void maskEmail() {
        assertEquals("ab***@x.vn", ForgotPasswordService.maskEmail("abcdef@x.vn"));
        assertEquals("a***@x.vn", ForgotPasswordService.maskEmail("a@x.vn"));
        assertEquals("***", ForgotPasswordService.maskEmail("khong-co-a-cong"));
        assertEquals("***", ForgotPasswordService.maskEmail("@x.vn"));
    }

    @Test
    @DisplayName("Phien da chet (OTP va token deu het han) bi don khi co yeu cau moi")
    void deadSessionsArePurged() {
        Student other = new Student();
        other.setUserId("sv002");
        other.setEmail("sv002@school.edu.vn");
        other.setFullName("B");
        other.setStatus(AccountStatus.ACTIVE);
        when(userRepo.findById("sv002")).thenReturn(Optional.of(other));

        service.requestOtp(req(USER, EMAIL));
        ReflectionTestUtils.setField(session(USER), "otpExpiresAt", Instant.now().minusSeconds(5));
        assertEquals(1, sessionCount());

        service.requestOtp(req("sv002", "sv002@school.edu.vn"));

        assertEquals(1, sessionCount());
        assertNull(session(USER));
        assertFalse(session("sv002") == null);
    }

    @Test
    @DisplayName("Ten tai khoan duoc chuan hoa chu thuong khi luu phien")
    void sessionKeyIsNormalized() {
        service.requestOtp(req("  SV001 ", EMAIL));
        assertNotNull(session("sv001"));
    }
}
