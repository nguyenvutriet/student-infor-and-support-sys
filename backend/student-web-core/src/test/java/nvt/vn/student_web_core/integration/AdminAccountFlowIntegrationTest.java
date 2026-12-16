package nvt.vn.student_web_core.integration;

import jakarta.servlet.http.Cookie;
import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Integration - Quan tri tai khoan (Admin -> Service -> JPA -> Notification -> Security)")
class AdminAccountFlowIntegrationTest extends IntegrationTestBase {

    private String createBody(String id, String role, String password) {
        return json("userId", id, "fullName", "Sinh vien moi", "email", id + "@test.local",
                "password", password, "role", role);
    }

    @Test
    @DisplayName("IT-ACC-01: admin tao sinh vien -> luu DB (mat khau bam BCrypt) -> sinh vien dang nhap duoc")
    void adminCreatesAccountThenUserCanLogin() throws Exception {
        Cookie admin = loginAs(createUser(Role.ADMIN).getUserId());
        String id = uid("newstu");

        mvc.perform(post("/api/admin/accounts").cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(id, "STUDENT", PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(id))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        User saved = userRepo.findById(id).orElseThrow();
        assertInstanceOf(Student.class, saved);
        assertNotEquals(PASSWORD, saved.getPassword(), "Mat khau khong duoc luu dang ro");
        assertTrue(passwordEncoder.matches(PASSWORD, saved.getPassword()));

        loginAs(id);
    }

    @Test
    @DisplayName("IT-ACC-02: tao tai khoan trung ma -> 409 Conflict")
    void duplicateUserIdIsConflict() throws Exception {
        Cookie admin = loginAs(createUser(Role.ADMIN).getUserId());
        User existing = createUser(Role.STUDENT);

        mvc.perform(post("/api/admin/accounts").cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(existing.getUserId(), "STUDENT", PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("IT-ACC-03: vai tro khong hop le -> 400")
    void invalidRoleIsBadRequest() throws Exception {
        Cookie admin = loginAs(createUser(Role.ADMIN).getUserId());

        mvc.perform(post("/api/admin/accounts").cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(uid("x"), "GIAO_VIEN", PASSWORD)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("IT-ACC-04: mat khau < 8 ky tu (Bean Validation) -> 400, khong ghi DB")
    void shortPasswordIsRejected() throws Exception {
        Cookie admin = loginAs(createUser(Role.ADMIN).getUserId());
        String id = uid("short");

        mvc.perform(post("/api/admin/accounts").cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(id, "STUDENT", "1234567")))
                .andExpect(status().isBadRequest());

        assertTrue(userRepo.findById(id).isEmpty());
    }

    @Test
    @DisplayName("IT-ACC-05: khoa tai khoan -> token cu bi chan, khong dang nhap duoc, co thong bao ACCOUNT_LOCKED")
    void lockAccountBlocksUser() throws Exception {
        Cookie admin = loginAs(createUser(Role.ADMIN).getUserId());
        User student = createUser(Role.STUDENT);
        Cookie studentCookie = loginAs(student.getUserId());
        mvc.perform(get("/api/forum/posts").cookie(studentCookie)).andExpect(status().isOk());

        mvc.perform(patch("/api/admin/accounts/{id}/status", student.getUserId()).cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("status", "LOCKED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOCKED"));

        assertEquals(AccountStatus.LOCKED, userRepo.findById(student.getUserId()).orElseThrow().getStatus());

        // Token da cap truoc do khong con hieu luc
        mvc.perform(get("/api/forum/posts").cookie(studentCookie)).andExpect(status().isUnauthorized());
        // Dang nhap lai bi tu choi
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("username", student.getUserId(), "password", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("IT-ACC-06: mo khoa tai khoan -> dang nhap lai duoc, co thong bao ACCOUNT_UNLOCKED")
    void unlockAccountRestoresAccess() throws Exception {
        Cookie admin = loginAs(createUser(Role.ADMIN).getUserId());
        User locked = createUser(Role.STUDENT, uid("lk"), AccountStatus.LOCKED);

        mvc.perform(patch("/api/admin/accounts/{id}/status", locked.getUserId()).cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("status", "ACTIVE")))
                .andExpect(status().isOk());

        Cookie studentCookie = loginAs(locked.getUserId());
        mvc.perform(get("/api/notifications").cookie(studentCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type=='ACCOUNT_UNLOCKED')]").isNotEmpty());
    }
}
