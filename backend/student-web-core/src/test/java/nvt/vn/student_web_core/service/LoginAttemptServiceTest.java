package nvt.vn.student_web_core.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("LoginAttemptService - khoa dang nhap khi sai nhieu lan")
class LoginAttemptServiceTest {

    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        service = new LoginAttemptService();
    }

    private void fail(String user, int times) {
        for (int i = 0; i < times; i++) {
            service.loginFailed(user);
        }
    }

    @Test
    @DisplayName("Hang so cau hinh: 5 lan, khoa 5 phut")
    void constants() {
        assertEquals(5, LoginAttemptService.MAX_ATTEMPTS);
        assertEquals(5, LoginAttemptService.LOCK_TIME.toMinutes());
    }

    @Test
    @DisplayName("Tai khoan moi khong bi khoa va khong con thoi gian cho")
    void newKey_isNotBlocked() {
        assertFalse(service.isBlocked("sv001"));
        assertEquals(0, service.getSecondsLeft("sv001"));
    }

    @Test
    @DisplayName("Sai it hon 5 lan chua bi khoa")
    void failuresBelowLimit_notBlocked() {
        fail("sv001", 4);
        assertFalse(service.isBlocked("sv001"));
        assertEquals(0, service.getSecondsLeft("sv001"));
    }

    @Test
    @DisplayName("Lan sai thu 5 -> bi khoa, thoi gian cho trong (0, 300] giay")
    void fifthFailure_blocksAccount() {
        fail("sv001", 5);
        assertTrue(service.isBlocked("sv001"));
        long left = service.getSecondsLeft("sv001");
        assertTrue(left > 0 && left <= 300, "left=" + left);
    }

    @Test
    @DisplayName("Dang nhap thanh cong xoa bo dem va mo khoa")
    void loginSucceeded_resetsCounter() {
        fail("sv001", 5);
        assertTrue(service.isBlocked("sv001"));

        service.loginSucceeded("sv001");

        assertFalse(service.isBlocked("sv001"));
        fail("sv001", 4);
        assertFalse(service.isBlocked("sv001"));
    }

    @Test
    @DisplayName("Ten dang nhap duoc chuan hoa (trim, khong phan biet hoa thuong)")
    void keyIsNormalized() {
        service.loginFailed("  SV001 ");
        service.loginFailed("sv001");
        service.loginFailed("Sv001");
        service.loginFailed("sV001 ");
        service.loginFailed("SV001");
        assertTrue(service.isBlocked("sv001"));
    }

    @Test
    @DisplayName("Moi ten dang nhap duoc dem rieng")
    void keysAreIndependent() {
        fail("a", 5);
        assertTrue(service.isBlocked("a"));
        assertFalse(service.isBlocked("b"));
    }

    @Test
    @DisplayName("username null duoc xem nhu chuoi rong, khong nem loi")
    void nullUsername_isSafe() {
        service.loginFailed(null);
        assertFalse(service.isBlocked(null));
        service.loginSucceeded(null);
    }
}
