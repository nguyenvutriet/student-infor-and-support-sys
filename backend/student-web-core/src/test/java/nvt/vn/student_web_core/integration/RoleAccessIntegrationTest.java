package nvt.vn.student_web_core.integration;

import jakarta.servlet.http.Cookie;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Integration - Phan quyen theo vai tro (SecurityFilterChain + JWT filter)")
class RoleAccessIntegrationTest extends IntegrationTestBase {

    private static final String SCHEDULES = "/api/student/schedules?from=2026-01-01&to=2026-01-31";

    @ParameterizedTest(name = "IT-RBAC-01: {0} goi {1} -> 403")
    @DisplayName("Sai vai tro -> 403 Forbidden")
    @CsvSource({
            "STUDENT,/api/admin/accounts",
            "STAFF,/api/admin/accounts",
            "ADMIN,/api/student/schedules?from=2026-01-01&to=2026-01-31",
            "STAFF,/api/student/schedules?from=2026-01-01&to=2026-01-31",
            "STUDENT,/api/staff/documents",
            "ADMIN,/api/staff/documents"
    })
    void wrongRoleIsForbidden(String role, String url) throws Exception {
        User user = createUser(Role.valueOf(role));
        Cookie cookie = loginAs(user.getUserId());

        mvc.perform(get(url).cookie(cookie)).andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "IT-RBAC-02: {0} goi {1} -> 200")
    @DisplayName("Dung vai tro -> 200 OK")
    @CsvSource({
            "ADMIN,/api/admin/accounts",
            "STUDENT,/api/forum/posts",
            "STAFF,/api/forum/posts",
            "ADMIN,/api/notifications",
            "STUDENT,/api/student/schedules?from=2026-01-01&to=2026-01-31"
    })
    void rightRoleIsAllowed(String role, String url) throws Exception {
        User user = createUser(Role.valueOf(role));
        Cookie cookie = loginAs(user.getUserId());

        mvc.perform(get(url).cookie(cookie)).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "IT-RBAC-03: chua dang nhap goi {0} -> 401")
    @DisplayName("Chua dang nhap -> 401 Unauthorized")
    @CsvSource({
            "/api/forum/posts",
            "/api/admin/accounts",
            "/api/notifications"
    })
    void anonymousIsUnauthorized(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }
}
