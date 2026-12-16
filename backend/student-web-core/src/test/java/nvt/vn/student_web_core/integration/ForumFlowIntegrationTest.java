package nvt.vn.student_web_core.integration;

import jakarta.servlet.http.Cookie;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Integration - Dien dan (Controller -> PostService -> JPA -> NotificationService)")
class ForumFlowIntegrationTest extends IntegrationTestBase {

    private User author;
    private Cookie authorCookie;
    private Cookie staffCookie;

    @BeforeEach
    void seedUsers() throws Exception {
        author = createUser(Role.STUDENT);
        authorCookie = loginAs(author.getUserId());
        staffCookie = loginAs(createUser(Role.STAFF).getUserId());
    }


    private int createPost(String title) throws Exception {
        MvcResult r = mvc.perform(post("/api/forum/posts").cookie(authorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("title", title, "content", "Noi dung bai viet kiem thu")))
                .andExpect(status().isCreated())
                .andReturn();
        Matcher m = Pattern.compile("\"postId\"\\s*:\\s*(\\d+)").matcher(r.getResponse().getContentAsString());
        assertTrue(m.find(), "Phan hoi phai co postId");
        return Integer.parseInt(m.group(1));
    }

    @Test
    @DisplayName("IT-FRM-01: tao bai viet -> doc lai dung noi dung va tac gia")
    void createThenReadPost() throws Exception {
        int id = createPost("Bai viet IT-FRM-01");

        mvc.perform(get("/api/forum/posts/{id}", id).cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Bai viet IT-FRM-01"))
                .andExpect(jsonPath("$.authorId").value(author.getUserId()));
    }

    @Test
    @DisplayName("IT-FRM-02: tieu de/noi dung trong -> 400")
    void blankTitleIsRejected() throws Exception {
        mvc.perform(post("/api/forum/posts").cookie(authorCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("title", "", "content", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("IT-FRM-03: nguoi khac binh luan -> tac gia nhan thong bao NEW_COMMENT")
    void commentCreatesNotificationForAuthor() throws Exception {
        int id = createPost("Bai viet IT-FRM-03");

        mvc.perform(post("/api/forum/posts/{id}/comments", id).cookie(staffCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("content", "Binh luan thu nghiem")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Binh luan thu nghiem"));

        mvc.perform(get("/api/notifications").cookie(authorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.type=='NEW_COMMENT')]").isNotEmpty());
        mvc.perform(get("/api/notifications/unread-count").cookie(authorCookie))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("IT-FRM-04: binh luan rong -> 400")
    void blankCommentIsRejected() throws Exception {
        int id = createPost("Bai viet IT-FRM-04");

        mvc.perform(post("/api/forum/posts/{id}/comments", id).cookie(staffCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("content", "   ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("IT-FRM-05: tha cam xuc roi doi loai -> moi nguoi chi co 1 cam xuc")
    void reactionIsReplacedNotDuplicated() throws Exception {
        int id = createPost("Bai viet IT-FRM-05");

        mvc.perform(put("/api/forum/posts/{id}/reaction", id).param("reactionType", "LIKE").cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reactionCount").value(1))
                .andExpect(jsonPath("$.myReaction").value("LIKE"));

        mvc.perform(put("/api/forum/posts/{id}/reaction", id).param("reactionType", "LOVE").cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reactionCount").value(1))
                .andExpect(jsonPath("$.myReaction").value("LOVE"));
    }

    @Test
    @DisplayName("IT-FRM-06: go cam xuc -> so cam xuc ve 0; loai cam xuc sai -> 400")
    void removeReactionAndInvalidType() throws Exception {
        int id = createPost("Bai viet IT-FRM-06");
        mvc.perform(put("/api/forum/posts/{id}/reaction", id).param("reactionType", "WOW").cookie(staffCookie))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/forum/posts/{id}/reaction", id).cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reactionCount").value(0));

        mvc.perform(put("/api/forum/posts/{id}/reaction", id).param("reactionType", "KHONGCO").cookie(staffCookie))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("IT-FRM-07: bai viet khong ton tai -> 404")
    void unknownPostIsNotFound() throws Exception {
        mvc.perform(get("/api/forum/posts/{id}", 99999999).cookie(staffCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("IT-FRM-08: luu bai viet -> xuat hien trong muc da luu; bo luu -> bien mat")
    void saveAndUnsavePost() throws Exception {
        int id = createPost("Bai viet IT-FRM-08");

        mvc.perform(post("/api/forum/posts/{id}/save", id).cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));
        mvc.perform(get("/api/forum/saved").cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].postId").value(id));

        mvc.perform(delete("/api/forum/posts/{id}/save", id).cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(false));
        mvc.perform(get("/api/forum/saved").cookie(staffCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }
}
