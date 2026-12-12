package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.Admin;
import nvt.vn.student_web_core.model.Comment;
import nvt.vn.student_web_core.model.ForumPost;
import nvt.vn.student_web_core.model.NotificationType;
import nvt.vn.student_web_core.model.Report;
import nvt.vn.student_web_core.model.Staff;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.payload.ReportRequest;
import nvt.vn.student_web_core.payload.ReportResponse;
import nvt.vn.student_web_core.repository.CommentRepo;
import nvt.vn.student_web_core.repository.ForumPostRepo;
import nvt.vn.student_web_core.repository.ReportRepo;
import nvt.vn.student_web_core.repository.StaffRepo;
import nvt.vn.student_web_core.repository.StudentRepo;
import nvt.vn.student_web_core.repository.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ReportServiceImpl - bao cao bai viet / binh luan")
class ReportServiceImplTest {

    @Mock
    private ForumPostRepo forumPostRepo;
    @Mock
    private UserRepo userRepo;
    @Mock
    private StudentRepo studentRepo;
    @Mock
    private StaffRepo staffRepo;
    @Mock
    private ReportRepo reportRepo;
    @Mock
    private CommentRepo commentRepo;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ReportServiceImpl service;

    private Student student;
    private Staff staff;
    private ForumPost post;
    private Comment comment;

    @BeforeEach
    void setUp() {
        student = new Student();
        student.setUserId("sv001");
        staff = new Staff();
        staff.setUserId("st001");
        post = new ForumPost();
        post.setPostId(1);
        comment = new Comment();
        comment.setCommentId(2);

        when(userRepo.findById("sv001")).thenReturn(Optional.of(student));
        when(userRepo.findById("st001")).thenReturn(Optional.of(staff));
        when(studentRepo.findById("sv001")).thenReturn(Optional.of(student));
        when(staffRepo.findById("st001")).thenReturn(Optional.of(staff));
        when(forumPostRepo.findById(1)).thenReturn(Optional.of(post));
        when(commentRepo.findById(2)).thenReturn(Optional.of(comment));
        when(reportRepo.save(any(Report.class))).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setReportId(42);
            return r;
        });
    }

    private static ReportRequest request(String type, Integer id, String reason) {
        ReportRequest r = new ReportRequest();
        r.setTargetType(type);
        r.setTargetId(id);
        r.setReason(reason);
        return r;
    }

    @Test
    @DisplayName("Sinh vien bao cao bai viet: luu Report gan voi sinh vien + bai, gui thong bao xac nhan")
    void studentReportsPost() {
        ReportResponse res = service.reportPostOrComment(request("POST", 1, "Spam"), "sv001");

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepo).save(captor.capture());
        Report saved = captor.getValue();
        assertEquals("Spam", saved.getReason());
        assertSame(post, saved.getForumPost());
        assertNull(saved.getComment());
        assertSame(student, saved.getStudent());
        assertNull(saved.getStaff());
        assertNotNull(saved.getCreateAt());
        assertEquals(42, res.getReportId());
        verify(notificationService).send(eq("sv001"), eq(NotificationType.REPORT_SUBMITTED_CONFIRMATION), anyString());
    }

    @Test
    @DisplayName("Nhan vien bao cao binh luan: gan voi staff + binh luan")
    void staffReportsComment() {
        ReportResponse res = service.reportPostOrComment(request("COMMENT", 2, "Xuc pham"), "st001");

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepo).save(captor.capture());
        Report saved = captor.getValue();
        assertSame(comment, saved.getComment());
        assertNull(saved.getForumPost());
        assertSame(staff, saved.getStaff());
        assertNull(saved.getStudent());
        assertEquals(42, res.getReportId());
    }

    @Test
    @DisplayName("Loai doi tuong khong hop le (ke ca null / sai hoa thuong) -> IllegalArgumentException")
    void invalidTargetType() {
        assertThrows(IllegalArgumentException.class, () -> service.reportPostOrComment(request("USER", 1, "x"), "sv001"));
        assertThrows(IllegalArgumentException.class, () -> service.reportPostOrComment(request(null, 1, "x"), "sv001"));
        assertThrows(IllegalArgumentException.class, () -> service.reportPostOrComment(request("post", 1, "x"), "sv001"));
        verify(reportRepo, never()).save(any());
    }

    @Test
    @DisplayName("Nguoi dung / bai viet / binh luan khong ton tai -> RuntimeException")
    void notFound() {
        when(userRepo.findById("ghost")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.reportPostOrComment(request("POST", 1, "x"), "ghost"));

        when(forumPostRepo.findById(9)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.reportPostOrComment(request("POST", 9, "x"), "sv001"));

        when(commentRepo.findById(9)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.reportPostOrComment(request("COMMENT", 9, "x"), "sv001"));
        verify(reportRepo, never()).save(any());
    }

    @Test
    @DisplayName("Co User nhung thieu ban ghi Student / Staff -> RuntimeException")
    void missingRoleRecord() {
        when(studentRepo.findById("sv001")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.reportPostOrComment(request("POST", 1, "x"), "sv001"));

        when(staffRepo.findById("st001")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.reportPostOrComment(request("POST", 1, "x"), "st001"));
    }

    @Test
    @DisplayName("Quan tri vien khong duoc gui bao cao")
    void adminNotAllowed() {
        Admin admin = new Admin();
        admin.setUserId("ad001");
        when(userRepo.findById("ad001")).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class, () -> service.reportPostOrComment(request("POST", 1, "x"), "ad001"));
        verify(reportRepo, never()).save(any());
        verify(notificationService, never()).send(anyString(), any(), anyString());
    }
}
