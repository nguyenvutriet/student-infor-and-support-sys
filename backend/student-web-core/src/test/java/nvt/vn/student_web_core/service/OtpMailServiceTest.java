package nvt.vn.student_web_core.service;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import nvt.vn.student_web_core.handler.ForgotPasswordException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("OtpMailService - gui email OTP")
class OtpMailServiceTest {

    @Mock
    private ObjectProvider<JavaMailSender> provider;
    @Mock
    private JavaMailSender sender;

    private OtpMailService service;
    private MimeMessage message;

    @BeforeEach
    void setUp() {
        service = new OtpMailService(provider);
        ReflectionTestUtils.setField(service, "smtpUsername", "smtp@school.edu.vn");
        ReflectionTestUtils.setField(service, "mailFrom", "");
        ReflectionTestUtils.setField(service, "devLogOtp", false);
        message = new MimeMessage(Session.getInstance(new Properties()));
        when(provider.getIfAvailable()).thenReturn(sender);
        when(sender.createMimeMessage()).thenReturn(message);
    }

    @Test
    @DisplayName("Gui mail: dung nguoi nhan, tieu de, nguoi gui (mac dinh la tai khoan SMTP) va chua ma OTP")
    void sendsMail() throws Exception {
        service.sendOtp("sv001@school.edu.vn", "Nguyen Van A", "123456", 5);

        verify(sender).send(message);
        assertEquals("sv001@school.edu.vn", message.getRecipients(Message.RecipientType.TO)[0].toString());
        assertEquals("[HCMUTE] Mã OTP đặt lại mật khẩu", message.getSubject());
        assertEquals("smtp@school.edu.vn", message.getFrom()[0].toString());
        String html = message.getContent().toString();
        assertTrue(html.contains("123456"));
        assertTrue(html.contains("Nguyen Van A"));
        assertTrue(html.contains("5 phút"));
    }

    @Test
    @DisplayName("Co cau hinh mail-from thi uu tien mail-from")
    void usesConfiguredFrom() throws Exception {
        ReflectionTestUtils.setField(service, "mailFrom", "no-reply@school.edu.vn");
        service.sendOtp("a@x.vn", "A", "111111", 5);
        assertEquals("no-reply@school.edu.vn", message.getFrom()[0].toString());
    }

    @Test
    @DisplayName("Khong co nguoi gui nao duoc cau hinh -> khong dat From")
    void noFromConfigured() throws Exception {
        ReflectionTestUtils.setField(service, "smtpUsername", "");
        service.sendOtp("a@x.vn", "A", "111111", 5);
        assertNull(message.getFrom());
    }

    @Test
    @DisplayName("Ten trong -> 'ban'; ten chua HTML duoc escape")
    void nameHandling() throws Exception {
        service.sendOtp("a@x.vn", "  ", "111111", 5);
        String blank = message.getContent().toString();
        assertTrue(blank.contains("<b>b"));
        assertFalse(blank.contains("<b></b>"));

        MimeMessage second = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(second);
        service.sendOtp("a@x.vn", "<script>x</script>", "111111", 5);
        String html = second.getContent().toString();
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));

        MimeMessage third = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(third);
        service.sendOtp("a@x.vn", null, "111111", 5);
        assertFalse(third.getContent().toString().contains("<b></b>"));
        assertFalse(third.getContent().toString().contains("null"));
    }

    @Test
    @DisplayName("Chua cau hinh SMTP -> 503 MAIL_NOT_CONFIGURED")
    void mailNotConfigured() {
        when(provider.getIfAvailable()).thenReturn(null);

        ForgotPasswordException ex = assertThrows(ForgotPasswordException.class,
                () -> service.sendOtp("a@x.vn", "A", "111111", 5));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertEquals("MAIL_NOT_CONFIGURED", ex.getCode());
    }

    @Test
    @DisplayName("Chua cau hinh SMTP nhung bat dev-log-otp -> chi ghi log, khong nem loi")
    void devLogOtpWithoutMailSender() {
        ReflectionTestUtils.setField(service, "devLogOtp", true);
        when(provider.getIfAvailable()).thenReturn(null);

        service.sendOtp("a@x.vn", "A", "111111", 5);

        verify(sender, never()).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Co SMTP va dev-log-otp bat: van gui mail that")
    void devLogOtpWithMailSender() {
        ReflectionTestUtils.setField(service, "devLogOtp", true);
        service.sendOtp("a@x.vn", "A", "111111", 5);
        verify(sender).send(message);
    }

    @Test
    @DisplayName("Loi gui mail (MailException) -> 503 MAIL_SEND_FAILED")
    void sendFails() {
        doThrow(new MailSendException("smtp down")).when(sender).send(any(MimeMessage.class));

        ForgotPasswordException ex = assertThrows(ForgotPasswordException.class,
                () -> service.sendOtp("a@x.vn", "A", "111111", 5));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertEquals("MAIL_SEND_FAILED", ex.getCode());
    }

    @Test
    @DisplayName("Dia chi nguoi nhan sai dinh dang (MessagingException) -> 503 MAIL_SEND_FAILED")
    void invalidRecipient() {
        ForgotPasswordException ex = assertThrows(ForgotPasswordException.class,
                () -> service.sendOtp("khong hop le @@", "A", "111111", 5));
        assertEquals("MAIL_SEND_FAILED", ex.getCode());
    }
}
