
package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.admin.AdminAccountCreateRequest;
import nvt.vn.student_web_core.payload.admin.AdminAccountResponse;
import nvt.vn.student_web_core.payload.admin.AdminAccountUpdateRequest;
import nvt.vn.student_web_core.repository.UserRepo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAccountServiceTest {

    @Mock
    private UserRepo userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AdminAccountService adminAccountService;

    private Student student;
    private Staff staff;

    @BeforeEach
    void setUp() {
        student = new Student();
        student.setUserId("SV001");
        student.setFullName("Nguyen Van A");
        student.setEmail("a@student.edu.vn");
        student.setStatus(AccountStatus.ACTIVE);

        staff = new Staff();
        staff.setUserId("NV001");
        staff.setFullName("Nguyen Van B");
        staff.setEmail("b@university.edu.vn");
        staff.setStatus(AccountStatus.LOCKED);
    }

    // 1. Lấy danh sách tài khoản
    @Test
    void testListAccounts_success() {

        when(userRepository.findAll())
                .thenReturn(List.of(student, staff));

        List<AdminAccountResponse> result =
                adminAccountService.list(null, null, null);

        assertNotNull(result);
        assertEquals(2, result.size());

        verify(userRepository).findAll();
    }

    // 2. Tìm kiếm và lọc tài khoản
    @Test
    void testListAccounts_filterByRoleAndStatus() {

        when(userRepository.findAll())
                .thenReturn(List.of(student, staff));

        List<AdminAccountResponse> result =
                adminAccountService.list(
                        null,
                        "STUDENT",
                        "ACTIVE"
                );

        assertEquals(1, result.size());
        assertEquals("SV001", result.get(0).userId());
        assertEquals("STUDENT", result.get(0).role());
        assertEquals("ACTIVE", result.get(0).status());
    }

    // 3. Xem chi tiết tài khoản thành công
    @Test
    void testDetailAccount_success() {

        when(userRepository.findById("SV001"))
                .thenReturn(Optional.of(student));

        AdminAccountResponse result =
                adminAccountService.detail("SV001");

        assertNotNull(result);
        assertEquals("SV001", result.userId());
        assertEquals("Nguyen Van A", result.fullName());
        assertEquals("STUDENT", result.role());
        assertEquals("ACTIVE", result.status());
    }

    // 4. Xem tài khoản không tồn tại
    @Test
    void testDetailAccount_notFound_throwsException() {

        when(userRepository.findById("UNKNOWN"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminAccountService.detail("UNKNOWN")
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // 5. Tạo tài khoản sinh viên thành công
    @Test
    void testCreateAccount_success() {

        AdminAccountCreateRequest request =
                new AdminAccountCreateRequest(
                        "SV002",
                        "Tran Van C",
                        "c@student.edu.vn",
                        "Password123",
                        "STUDENT",
                        "ACTIVE"
                );

        when(userRepository.existsById("SV002"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AdminAccountResponse result =
                adminAccountService.create(request);

        assertNotNull(result);
        assertEquals("SV002", result.userId());
        assertEquals("Tran Van C", result.fullName());
        assertEquals("STUDENT", result.role());
        assertEquals("ACTIVE", result.status());

        verify(passwordEncoder).encode("Password123");
        verify(userRepository).save(any(Student.class));
    }

    // 6. Tạo tài khoản trùng mã
    @Test
    void testCreateAccount_duplicateId_throwsException() {

        AdminAccountCreateRequest request =
                new AdminAccountCreateRequest(
                        "SV001",
                        "Tran Van C",
                        "c@student.edu.vn",
                        "Password123",
                        "STUDENT",
                        "ACTIVE"
                );

        when(userRepository.existsById("SV001"))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminAccountService.create(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
    }

    // 7. Role không hợp lệ
    @Test
    void testCreateAccount_invalidRole_throwsException() {

        AdminAccountCreateRequest request =
                new AdminAccountCreateRequest(
                        "SV003",
                        "Tran Van C",
                        "c@student.edu.vn",
                        "Password123",
                        "INVALID_ROLE",
                        "ACTIVE"
                );

        when(userRepository.existsById("SV003"))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminAccountService.create(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
    }

    // 8. Cập nhật tài khoản
    @Test
    void testUpdateAccount_success() {

        AdminAccountUpdateRequest request =
                new AdminAccountUpdateRequest(
                        "Nguyen Van A Updated",
                        "updated@student.edu.vn",
                        null,
                        "ACTIVE"
                );

        when(userRepository.findById("SV001"))
                .thenReturn(Optional.of(student));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AdminAccountResponse result =
                adminAccountService.update("SV001", request);

        assertEquals("Nguyen Van A Updated", result.fullName());
        assertEquals("updated@student.edu.vn", result.email());
        assertEquals("ACTIVE", result.status());

        verify(userRepository).save(student);
    }

    // 9. Khóa tài khoản
    @Test
    void testChangeStatus_lockAccount_success() {

        when(userRepository.findById("SV001"))
                .thenReturn(Optional.of(student));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AdminAccountResponse result =
                adminAccountService.changeStatus(
                        "SV001",
                        "LOCKED"
                );

        assertEquals("LOCKED", result.status());
        assertEquals(AccountStatus.LOCKED, student.getStatus());

        verify(notificationService).send(
                eq("SV001"),
                eq(NotificationType.ACCOUNT_LOCKED),
                anyString()
        );

        verify(userRepository).save(student);
    }

    // 10. Mở khóa tài khoản
    @Test
    void testChangeStatus_unlockAccount_success() {

        when(userRepository.findById("NV001"))
                .thenReturn(Optional.of(staff));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AdminAccountResponse result =
                adminAccountService.changeStatus(
                        "NV001",
                        "ACTIVE"
                );

        assertEquals("ACTIVE", result.status());
        assertEquals(AccountStatus.ACTIVE, staff.getStatus());

        verify(notificationService).send(
                eq("NV001"),
                eq(NotificationType.ACCOUNT_UNLOCKED),
                anyString()
        );

        verify(userRepository).save(staff);
    }

    // 11. Đổi trạng thái tài khoản không tồn tại
    @Test
    void testChangeStatus_accountNotFound_throwsException() {

        when(userRepository.findById("UNKNOWN"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> adminAccountService.changeStatus(
                        "UNKNOWN",
                        "LOCKED"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(notificationService);
    }
}
