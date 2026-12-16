package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.payload.ChangePasswordRequest;
import nvt.vn.student_web_core.repository.UserRepo;
import nvt.vn.student_web_core.util.AuthUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AccountServiceImpl - doi mat khau khi dang dang nhap")
class AccountServiceImplTest {

    @Mock
    private AuthUtil authUtil;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserRepo userRepo;

    @InjectMocks
    private AccountServiceImpl service;

    private Student user;

    @BeforeEach
    void setUp() {
        user = new Student();
        user.setUserId("sv001");
        user.setPassword("OLD_HASH");
        when(authUtil.loggedInUser()).thenReturn(user);
        when(passwordEncoder.matches("Old1234!", "OLD_HASH")).thenReturn(true);
        when(passwordEncoder.encode("New1234!")).thenReturn("NEW_HASH");
    }

    private static ChangePasswordRequest req(String current, String newPwd, String confirm) {
        ChangePasswordRequest r = new ChangePasswordRequest();
        r.setCurrentPassword(current);
        r.setNewPassword(newPwd);
        r.setConfirmPassword(confirm);
        return r;
    }

    private String errorOf(ChangePasswordRequest r) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.changePassword(r));
        verify(userRepo, never()).save(any());
        return ex.getMessage();
    }

    @Test
    @DisplayName("Doi mat khau thanh cong: ma hoa mat khau moi va luu")
    void success() {
        service.changePassword(req("Old1234!", "New1234!", "New1234!"));

        assertEquals("NEW_HASH", user.getPassword());
        verify(userRepo).save(user);
    }

    @Test
    @DisplayName("Thieu bat ky truong nao -> 'Vui long dien day du thong tin'")
    void missingFields() {
        assertEquals("Vui lòng điền đầy đủ thông tin", errorOf(req(null, "New1234!", "New1234!")));
        assertEquals("Vui lòng điền đầy đủ thông tin", errorOf(req("Old1234!", null, "New1234!")));
        assertEquals("Vui lòng điền đầy đủ thông tin", errorOf(req("Old1234!", "New1234!", null)));
    }

    @Test
    @DisplayName("Mat khau hien tai sai")
    void wrongCurrentPassword() {
        when(passwordEncoder.matches("Sai1234!", "OLD_HASH")).thenReturn(false);
        assertEquals("Mật khẩu hiện tại không đúng", errorOf(req("Sai1234!", "New1234!", "New1234!")));
    }

    @Test
    @DisplayName("Mat khau moi trung mat khau hien tai")
    void sameAsCurrent() {
        when(passwordEncoder.matches("Old1234!", "OLD_HASH")).thenReturn(true);
        assertEquals("Mật khẩu mới không được trùng với mật khẩu hiện tại", errorOf(req("Old1234!", "Old1234!", "Old1234!")));
    }

    @Test
    @DisplayName("Xac nhan khong khop mat khau moi")
    void confirmMismatch() {
        when(passwordEncoder.matches("Khac1234!", "OLD_HASH")).thenReturn(false);
        assertEquals("Mật khẩu mới và xác nhận mật khẩu không khớp", errorOf(req("Old1234!", "New1234!", "Khac1234!")));
    }

    @Test
    @DisplayName("Mat khau moi yeu (khong dat quy tac) bi tu choi")
    void weakPassword() {
        for (String weak : new String[]{"abcdef1!", "ABCDEF1!", "Abcdefg!", "Abcdefg1", "Ab1!"}) {
            when(passwordEncoder.matches(weak, "OLD_HASH")).thenReturn(false);
            String message = errorOf(req("Old1234!", weak, weak));
            assertTrue(message.startsWith("Mật khẩu mới không hợp lệ"), message);
        }
    }
}
