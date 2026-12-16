package nvt.vn.student_web_core.integration;

import jakarta.servlet.http.Cookie;
import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Integration - Xac thuc (Controller + Security + JWT + JPA + MySQL)")
class AuthIntegrationTest extends IntegrationTestBase {

    private org.springframework.test.web.servlet.ResultActions login(String user, String pass) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("username", user, "password", pass)));
    }

    @Test
    @DisplayName("IT-AUTH-01: dang nhap dung -> 200, tra thong tin va cookie JWT HttpOnly")
    void loginSuccess() throws Exception {
        User student = createUser(Role.STUDENT);

        MvcResult result = login(student.getUserId(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(student.getUserId()))
                .andExpect(jsonPath("$.role").value("ROLE_STUDENT"))
                .andReturn();

        Cookie cookie = result.getResponse().getCookie(jwtCookieName);
        assertNotNull(cookie);
        assertTrue(cookie.isHttpOnly(), "Cookie JWT phai HttpOnly");
    }

    @Test
    @DisplayName("IT-AUTH-02: sai mat khau -> 401")
    void loginWrongPassword() throws Exception {
        User student = createUser(Role.STUDENT);
        login(student.getUserId(), "sai-mat-khau")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("IT-AUTH-03: tai khoan khong ton tai -> 401")
    void loginUnknownUser() throws Exception {
        login(uid("khongco"), PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("IT-AUTH-04: bo trong ten dang nhap/mat khau -> 400")
    void loginBlankFields() throws Exception {
        login("", "").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("IT-AUTH-05: sai 5 lan lien tiep -> 429 + Retry-After, dung mat khau van bi khoa")
    void loginLockedAfterFiveFailures() throws Exception {
        User student = createUser(Role.STUDENT);

        for (int i = 1; i <= 4; i++) {
            login(student.getUserId(), "sai").andExpect(status().isUnauthorized());
        }
        login(student.getUserId(), "sai")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        login(student.getUserId(), PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("IT-AUTH-06: tai khoan bi khoa (LOCKED) -> 403")
    void loginLockedAccount() throws Exception {
        User locked = createUser(Role.STUDENT, uid("locked"), AccountStatus.LOCKED);
        login(locked.getUserId(), PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("IT-AUTH-07: co cookie hop le -> GET /api/auth/user tra dung nguoi dung")
    void currentUserWithCookie() throws Exception {
        User staff = createUser(Role.STAFF);
        Cookie cookie = loginAs(staff.getUserId());

        mvc.perform(get("/api/auth/user").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(staff.getUserId()))
                .andExpect(jsonPath("$.role").value("ROLE_STAFF"));
    }

    @Test
    @DisplayName("IT-AUTH-08: khong co cookie -> GET /api/auth/user tra 401")
    void currentUserWithoutCookie() throws Exception {
        mvc.perform(get("/api/auth/user")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("IT-AUTH-09: token bi sua/gia mao -> bi tu choi 401")
    void tamperedToken() throws Exception {
        User student = createUser(Role.STUDENT);
        String valid = loginAs(student.getUserId()).getValue();
        Cookie forged = new Cookie(jwtCookieName, valid.substring(0, valid.length() - 3) + "abc");

        mvc.perform(get("/api/forum/posts").cookie(forged)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/forum/posts").cookie(new Cookie(jwtCookieName, "khong.phai.jwt")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("IT-AUTH-10: dang xuat -> cookie JWT bi xoa (Max-Age = 0)")
    void logoutClearsCookie() throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cleared = result.getResponse().getCookie(jwtCookieName);
        assertNotNull(cleared);
        assertEquals(0, cleared.getMaxAge());
    }
}
