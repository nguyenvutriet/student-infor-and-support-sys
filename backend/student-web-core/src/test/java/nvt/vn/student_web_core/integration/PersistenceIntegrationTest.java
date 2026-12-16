package nvt.vn.student_web_core.integration;

import jakarta.persistence.EntityManager;
import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Admin;
import nvt.vn.student_web_core.model.Comment;
import nvt.vn.student_web_core.model.ForumPost;
import nvt.vn.student_web_core.model.Notification;
import nvt.vn.student_web_core.model.NotificationType;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.ScheduleEvent;
import nvt.vn.student_web_core.model.Staff;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.Vote;
import nvt.vn.student_web_core.model.VoteType;
import nvt.vn.student_web_core.repository.CommentRepo;
import nvt.vn.student_web_core.repository.ForumPostRepo;
import nvt.vn.student_web_core.repository.NotificationRepo;
import nvt.vn.student_web_core.repository.ScheduleEventRepo;
import nvt.vn.student_web_core.repository.VoteRepo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Transactional
@DisplayName("Integration - Tang truy cap du lieu (Spring Data JPA + MySQL)")
class PersistenceIntegrationTest extends IntegrationTestBase {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ScheduleEventRepo scheduleEventRepo;
    @Autowired
    private ForumPostRepo forumPostRepo;
    @Autowired
    private CommentRepo commentRepo;
    @Autowired
    private VoteRepo voteRepo;
    @Autowired
    private NotificationRepo notificationRepo;

    @Test
    @DisplayName("IT-DB-01: ke thua JOINED - luu 3 vai tro, doc lai dung lop con, dem theo vai tro")
    void joinedInheritance() {
        long adminsBefore = userRepo.countByRole(Role.ADMIN);
        User s = createUser(Role.STUDENT);
        User st = createUser(Role.STAFF);
        User a = createUser(Role.ADMIN);
        userRepo.flush();
        entityManager.clear();

        assertInstanceOf(Student.class, userRepo.findById(s.getUserId()).orElseThrow());
        assertInstanceOf(Staff.class, userRepo.findById(st.getUserId()).orElseThrow());
        assertInstanceOf(Admin.class, userRepo.findById(a.getUserId()).orElseThrow());
        assertEquals(adminsBefore + 1, userRepo.countByRole(Role.ADMIN));
    }

    @Test
    @DisplayName("IT-DB-02: findByEmail / existsByEmail / countByStatus")
    void queryByEmailAndStatus() {
        long lockedBefore = userRepo.countByStatus(AccountStatus.LOCKED);
        User u = createUser(Role.STUDENT, uid("mail"), AccountStatus.LOCKED);
        userRepo.flush();

        assertTrue(userRepo.existsByEmail(u.getEmail()));
        assertEquals(u.getUserId(), userRepo.findByEmail(u.getEmail()).orElseThrow().getUserId());
        assertFalse(userRepo.existsByEmail("khong.ton.tai@test.local"));
        assertEquals(lockedBefore + 1, userRepo.countByStatus(AccountStatus.LOCKED));
    }

    @Test
    @DisplayName("IT-DB-03: truy van lich theo khoang ngay - bien duoi gom, bien tren loai, sap xep tang dan")
    void scheduleRangeQueryBoundaries() {
        Student student = (Student) createUser(Role.STUDENT);
        saveSchedule(student, "A", LocalDate.of(2026, 5, 10));
        saveSchedule(student, "B", LocalDate.of(2026, 5, 1));
        saveSchedule(student, "C", LocalDate.of(2026, 5, 31));
        saveSchedule(student, "D", LocalDate.of(2026, 4, 30));
        scheduleEventRepo.flush();

        List<ScheduleEvent> found = scheduleEventRepo
                .findByStudent_UserIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                        student.getUserId(), LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31));

        assertEquals(List.of("B", "A"), found.stream().map(ScheduleEvent::getTitle).toList());
    }

    @Test
    @DisplayName("IT-DB-04: xoa bai viet -> binh luan va cam xuc di kem bi xoa (cascade)")
    void deletingPostCascades() {
        User author = createUser(Role.STUDENT);
        ForumPost post = new ForumPost();
        post.setTitle("Cascade");
        post.setContent("Noi dung");
        post.setCreateAt(LocalDateTime.now());
        post.setAuthor(author);

        Comment comment = new Comment();
        comment.setContent("Binh luan");
        comment.setCreateAt(LocalDateTime.now());
        comment.setUser(author);
        comment.setForumPost(post);
        post.getComments().add(comment);

        Vote vote = new Vote();
        vote.setVoteType(VoteType.LIKE);
        vote.setCreateAt(LocalDateTime.now());
        vote.setUser(author);
        vote.setForumPost(post);
        post.getVotes().add(vote);

        ForumPost saved = forumPostRepo.saveAndFlush(post);
        Integer postId = saved.getPostId();
        Integer commentId = saved.getComments().get(0).getCommentId();
        assertEquals(1, commentRepo.findByForumPost(saved).size());

        forumPostRepo.delete(saved);
        forumPostRepo.flush();

        assertTrue(forumPostRepo.findById(postId).isEmpty());
        assertTrue(commentRepo.findById(commentId).isEmpty(), "Binh luan phai bi xoa theo bai viet");
        assertTrue(voteRepo.findAll().stream().noneMatch(v -> v.getForumPost() != null
                && postId.equals(v.getForumPost().getPostId())));
    }

    @Test
    @DisplayName("IT-DB-05: dem thong bao chua doc chi tinh dung nguoi dung va trang thai")
    void unreadNotificationCount() {
        User u = createUser(Role.STUDENT);
        User other = createUser(Role.STUDENT);
        saveNotification(u, false);
        saveNotification(u, false);
        saveNotification(u, true);
        saveNotification(other, false);
        notificationRepo.flush();

        assertEquals(2, notificationRepo.countByUser_UserIdAndIsReadFalse(u.getUserId()));
        assertEquals(1, notificationRepo.countByUser_UserIdAndIsReadFalse(other.getUserId()));
    }

    @Test
    @DisplayName("IT-DB-06: native query thong ke bai viet theo thang chay duoc tren MySQL (DATE_FORMAT)")
    void monthlyPostStatisticsNativeQuery() {
        User author = createUser(Role.STUDENT);
        ForumPost post = new ForumPost();
        post.setTitle("Thong ke");
        post.setContent("Noi dung");
        post.setCreateAt(LocalDateTime.of(2026, 11, 15, 9, 0));
        post.setAuthor(author);
        forumPostRepo.saveAndFlush(post);

        List<Object[]> rows = forumPostRepo.countMonthlyPosts();

        assertTrue(rows.stream().anyMatch(r -> "2026-11".equals(String.valueOf(r[0]))),
                "Phai co dong thong ke cho thang 2026-11");
    }

    private void saveSchedule(Student s, String title, LocalDate start) {
        ScheduleEvent e = new ScheduleEvent();
        e.setTitle(title);
        e.setStartTime(start);
        e.setEndTime(start);
        e.setStudent(s);
        scheduleEventRepo.save(e);
    }

    private void saveNotification(User user, boolean read) {
        Notification n = new Notification();
        n.setUser(user);
        n.setContent("noi dung");
        n.setType(NotificationType.NEW_COMMENT);
        n.setRead(read);
        n.setCreateAt(LocalDateTime.now());
        notificationRepo.save(n);
    }
}
