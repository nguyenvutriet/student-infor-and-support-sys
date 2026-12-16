
package nvt.vn.student_web_core.controller.admin;

import nvt.vn.student_web_core.payload.admin.AdminAccountCreateRequest;
import nvt.vn.student_web_core.payload.admin.AdminAccountResponse;
import nvt.vn.student_web_core.payload.admin.AdminAccountUpdateRequest;
import nvt.vn.student_web_core.payload.admin.ChangeAccountStatusRequest;
import nvt.vn.student_web_core.service.AdminAccountService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAccountControllerTest {

    @Mock
    private AdminAccountService adminAccountService;

    @InjectMocks
    private AdminAccountController adminAccountController;

    private AdminAccountResponse accountResponse;

    @BeforeEach
    void setUp() {
        accountResponse = new AdminAccountResponse(
                "admin01",
                "Nguyen Van A",
                "admin01@gmail.com",
                "ADMIN",
                "ACTIVE",
                null,
                null
        );
    }

    // =========================================================
    // TEST 1: Lấy danh sách tài khoản không có bộ lọc
    // =========================================================

    @Test
    void list_withoutFilters_returnsAllAccounts() {

        // Arrange
        List<AdminAccountResponse> expected = List.of(
                accountResponse
        );

        when(adminAccountService.list(null, null, null))
                .thenReturn(expected);

        // Act
        List<AdminAccountResponse> result =
                adminAccountController.list(null, null, null);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(expected, result);

        verify(adminAccountService).list(null, null, null);
    }

    // =========================================================
    // TEST 2: Lấy danh sách tài khoản có bộ lọc
    // =========================================================

    @Test
    void list_withFilters_returnsFilteredAccounts() {

        // Arrange
        String keyword = "admin";
        String role = "ADMIN";
        String status = "ACTIVE";

        List<AdminAccountResponse> expected = List.of(
                accountResponse
        );

        when(adminAccountService.list(keyword, role, status))
                .thenReturn(expected);

        // Act
        List<AdminAccountResponse> result =
                adminAccountController.list(keyword, role, status);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(expected, result);

        verify(adminAccountService).list(
                keyword,
                role,
                status
        );
    }

    // =========================================================
    // TEST 3: Lấy chi tiết tài khoản thành công
    // =========================================================

    @Test
    void detail_existingUser_returnsAccountDetails() {

        // Arrange
        String userId = "admin01";

        when(adminAccountService.detail(userId))
                .thenReturn(accountResponse);

        // Act
        AdminAccountResponse result =
                adminAccountController.detail(userId);

        // Assert
        assertNotNull(result);
        assertEquals("admin01", result.userId());
        assertEquals("Nguyen Van A", result.fullName());
        assertEquals("admin01@gmail.com", result.email());
        assertEquals("ADMIN", result.role());
        assertEquals("ACTIVE", result.status());

        verify(adminAccountService).detail(userId);
    }

    // =========================================================
    // TEST 4: Tạo tài khoản thành công
    // =========================================================

    @Test
    void create_validRequest_returnsCreatedAccount() {

        // Arrange
        AdminAccountCreateRequest request =
                new AdminAccountCreateRequest(
                        "admin01",
                        "Nguyen Van A",
                        "admin01@gmail.com",
                        "Password123",
                        "ADMIN",
                        "ACTIVE"
                );

        when(adminAccountService.create(request))
                .thenReturn(accountResponse);

        // Act
        AdminAccountResponse result =
                adminAccountController.create(request);

        // Assert
        assertNotNull(result);
        assertEquals("admin01", result.userId());
        assertEquals("ADMIN", result.role());

        verify(adminAccountService).create(request);
    }

    // =========================================================
    // TEST 5: Cập nhật tài khoản thành công
    // =========================================================

    @Test
    void update_validRequest_returnsUpdatedAccount() {

        // Arrange
        String userId = "admin01";

        AdminAccountUpdateRequest request =
                new AdminAccountUpdateRequest(
                        "Nguyen Van B",
                        "admin02@gmail.com",
                        null,
                        "ACTIVE"
                );

        AdminAccountResponse updatedResponse =
                new AdminAccountResponse(
                        "admin01",
                        "Nguyen Van B",
                        "admin02@gmail.com",
                        "ADMIN",
                        "ACTIVE",
                        null,
                        null
                );

        when(adminAccountService.update(userId, request))
                .thenReturn(updatedResponse);

        // Act
        AdminAccountResponse result =
                adminAccountController.update(userId, request);

        // Assert
        assertNotNull(result);
        assertEquals("admin01", result.userId());
        assertEquals("Nguyen Van B", result.fullName());
        assertEquals("admin02@gmail.com", result.email());

        verify(adminAccountService).update(userId, request);
    }

    // =========================================================
    // TEST 6: Khóa tài khoản thành công
    // =========================================================

    @Test
    void changeStatus_lockAccount_returnsLockedAccount() {

        // Arrange
        String userId = "admin01";

        ChangeAccountStatusRequest request =
                new ChangeAccountStatusRequest("LOCKED");

        AdminAccountResponse lockedResponse =
                new AdminAccountResponse(
                        "admin01",
                        "Nguyen Van A",
                        "admin01@gmail.com",
                        "ADMIN",
                        "LOCKED",
                        null,
                        null
                );

        when(adminAccountService.changeStatus(userId, "LOCKED"))
                .thenReturn(lockedResponse);

        // Act
        AdminAccountResponse result =
                adminAccountController.changeStatus(userId, request);

        // Assert
        assertNotNull(result);
        assertEquals("admin01", result.userId());
        assertEquals("LOCKED", result.status());

        verify(adminAccountService).changeStatus(
                userId,
                "LOCKED"
        );
    }

    // =========================================================
    // TEST 7: Mở khóa tài khoản thành công
    // =========================================================

    @Test
    void changeStatus_unlockAccount_returnsActiveAccount() {

        // Arrange
        String userId = "admin01";

        ChangeAccountStatusRequest request =
                new ChangeAccountStatusRequest("ACTIVE");

        when(adminAccountService.changeStatus(userId, "ACTIVE"))
                .thenReturn(accountResponse);

        // Act
        AdminAccountResponse result =
                adminAccountController.changeStatus(userId, request);

        // Assert
        assertNotNull(result);
        assertEquals("admin01", result.userId());
        assertEquals("ACTIVE", result.status());

        verify(adminAccountService).changeStatus(
                userId,
                "ACTIVE"
        );
    }
}
