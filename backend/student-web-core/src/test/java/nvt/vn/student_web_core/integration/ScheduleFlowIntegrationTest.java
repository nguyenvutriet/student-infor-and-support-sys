package nvt.vn.student_web_core.integration;

import jakarta.servlet.http.Cookie;
import nvt.vn.student_web_core.model.Role;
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

@DisplayName("Integration - Lich bieu sinh vien (Controller -> ScheduleService -> JPA)")
class ScheduleFlowIntegrationTest extends IntegrationTestBase {

    private Cookie student;

    @BeforeEach
    void seed() throws Exception {
        student = loginAs(createUser(Role.STUDENT).getUserId());
    }

    private String body(String title, String start, String end) {
        return "{\"title\":\"" + title + "\",\"subject\":\"JAVA\",\"startTime\":\"" + start
                + "\",\"endTime\":\"" + end + "\",\"note\":\"ghi chu\"}";
    }

    private int create(Cookie who, String title, String start, String end) throws Exception {
        MvcResult r = mvc.perform(post("/api/student/schedules").cookie(who)
                        .contentType(MediaType.APPLICATION_JSON).content(body(title, start, end)))
                .andExpect(status().isCreated())
                .andReturn();
        Matcher m = Pattern.compile("\"scheduleId\"\\s*:\\s*(\\d+)").matcher(r.getResponse().getContentAsString());
        assertTrue(m.find());
        return Integer.parseInt(m.group(1));
    }

    @Test
    @DisplayName("IT-SCH-01: tao lich -> 201, doc lai trong khoang ngay va sap xep tang dan")
    void createAndListInRange() throws Exception {
        create(student, "Lich sau", "2026-03-20", "2026-03-20");
        create(student, "Lich truoc", "2026-03-10", "2026-03-11");

        mvc.perform(get("/api/student/schedules").param("from", "2026-03-01").param("to", "2026-03-31").cookie(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Lich truoc"))
                .andExpect(jsonPath("$[1].title").value("Lich sau"));
    }

    @Test
    @DisplayName("IT-SCH-02: bien khoang ngay - lich dung ngay 'to' duoc tinh, ngay sau 'to' thi khong")
    void rangeBoundaries() throws Exception {
        create(student, "Dung ngay cuoi", "2026-04-30", "2026-04-30");
        create(student, "Sau ngay cuoi", "2026-05-01", "2026-05-01");

        mvc.perform(get("/api/student/schedules").param("from", "2026-04-01").param("to", "2026-04-30").cookie(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Dung ngay cuoi"));
    }

    @Test
    @DisplayName("IT-SCH-03: sua lich cua chinh minh -> 200 va du lieu doi")
    void updateOwnSchedule() throws Exception {
        int id = create(student, "Ten cu", "2026-06-01", "2026-06-02");

        mvc.perform(put("/api/student/schedules/{id}", id).cookie(student)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Ten moi", "2026-06-01", "2026-06-03")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Ten moi"));
    }

    @Test
    @DisplayName("IT-SCH-04: sinh vien khac sua/xoa lich cua nguoi khac -> 400, du lieu khong doi")
    void otherStudentCannotModify() throws Exception {
        int id = create(student, "Lich rieng tu", "2026-07-01", "2026-07-01");
        Cookie intruder = loginAs(createUser(Role.STUDENT).getUserId());

        mvc.perform(put("/api/student/schedules/{id}", id).cookie(intruder)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Bi sua", "2026-07-01", "2026-07-01")))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/student/schedules/{id}", id).cookie(intruder))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/student/schedules").param("from", "2026-07-01").param("to", "2026-07-01").cookie(student))
                .andExpect(jsonPath("$[0].title").value("Lich rieng tu"));
    }

    @Test
    @DisplayName("IT-SCH-05: xoa lich -> 204, khong con trong danh sach")
    void deleteSchedule() throws Exception {
        int id = create(student, "Se bi xoa", "2026-08-05", "2026-08-05");

        mvc.perform(delete("/api/student/schedules/{id}", id).cookie(student))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/student/schedules").param("from", "2026-08-01").param("to", "2026-08-31").cookie(student))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("IT-SCH-06: ngay bat dau sau ngay ket thuc / tieu de rong -> 400")
    void invalidScheduleIsRejected() throws Exception {
        mvc.perform(post("/api/student/schedules").cookie(student)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Sai ngay", "2026-09-10", "2026-09-01")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/student/schedules").cookie(student)
                        .contentType(MediaType.APPLICATION_JSON).content(body(" ", "2026-09-01", "2026-09-02")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("IT-SCH-07: khoang tim kiem from > to -> 400")
    void invertedRangeIsRejected() throws Exception {
        mvc.perform(get("/api/student/schedules").param("from", "2026-10-31").param("to", "2026-10-01").cookie(student))
                .andExpect(status().isBadRequest());
    }
}
