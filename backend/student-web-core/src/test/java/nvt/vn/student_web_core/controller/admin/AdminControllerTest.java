
package nvt.vn.student_web_core.controller.admin;

import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.admin.ResolveReportRequest;
import nvt.vn.student_web_core.repository.*;
import nvt.vn.student_web_core.service.NotificationService;
import nvt.vn.student_web_core.service.PostService;
import nvt.vn.student_web_core.util.AuthUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private ReportRepo reportRepo;

    @Mock
    private AdminRepo adminRepo;

    @Mock
    private ForumPostRepo forumPostRepo;

    @Mock
    private CommentRepo commentRepo;

    @Mock
    private PostService postService;

    @Mock
    private AuthUtil authUtil;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AdminController adminController;

    private Admin admin;
    private Student student;

    @BeforeEach
    void setUp() {
        admin = new Admin();
        admin.setUserId("admin01");
        admin.setFullName("Administrator");

        student = new Student();
        student.setUserId("student01");
        student.setFullName("Nguyen Van A");

        // Tạo Authentication đã xác thực
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "admin01",
                        "password",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ==========================================
    // 1. GET ALL REPORTS
    // ==========================================

    @Test
    void getAllReports_ShouldReturnEmptyList_WhenNoReports() {
        when(reportRepo.findAllReports()).thenReturn(List.of());

        ResponseEntity<List<Map<String, Object>>> response =
                adminController.getAllReports();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());

        verify(reportRepo).findAllReports();
    }

    // ==========================================
    // 2. HIDE FORUM POST
    // ==========================================

    @Test
    void hideForumPost_ShouldHidePost_WhenPostExists() {
        ForumPost post = new ForumPost();
        post.setPostId(1);
        post.setTitle("Test post");
        post.setStatus(ViewStatus.VISIBLE);
        post.setAuthor(student);

        when(forumPostRepo.findById(1)).thenReturn(Optional.of(post));

        ResponseEntity<?> response = adminController.hideForumPost(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(ViewStatus.HIDDEN, post.getStatus());

        verify(forumPostRepo).save(post);

        verify(notificationService).send(
                eq("student01"),
                eq(NotificationType.POST_HIDDEN),
                anyString()
        );
    }

    @Test
    void hideForumPost_ShouldReturnNotFound_WhenPostDoesNotExist() {
        when(forumPostRepo.findById(99)).thenReturn(Optional.empty());

        ResponseEntity<?> response = adminController.hideForumPost(99);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());

        verify(forumPostRepo, never()).save(any());
        verifyNoInteractions(notificationService);
    }

    @Test
    void hideForumPost_ShouldNotSaveAgain_WhenPostAlreadyHidden() {
        ForumPost post = new ForumPost();
        post.setPostId(1);
        post.setStatus(ViewStatus.HIDDEN);

        when(forumPostRepo.findById(1)).thenReturn(Optional.of(post));

        ResponseEntity<?> response = adminController.hideForumPost(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        verify(forumPostRepo, never()).save(any());
        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // 3. HIDE FORUM COMMENT
    // ==========================================

    @Test
    void hideForumComment_ShouldHideComment_WhenCommentExists() {
        Comment comment = new Comment();
        comment.setCommentId(1);
        comment.setActive(true);

        when(commentRepo.findById(1)).thenReturn(Optional.of(comment));

        ResponseEntity<?> response = adminController.hideForumComment(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(comment.isActive());

        verify(commentRepo).save(comment);
    }

    @Test
    void hideForumComment_ShouldThrowNotFound_WhenCommentDoesNotExist() {
        when(commentRepo.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminController.hideForumComment(99)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(commentRepo, never()).save(any());
    }

    // ==========================================
    // 4. RESTORE FORUM COMMENT
    // ==========================================

    @Test
    void restoreForumComment_ShouldActivateComment_WhenCommentExists() {
        Comment comment = new Comment();
        comment.setCommentId(1);
        comment.setActive(false);

        when(commentRepo.findById(1)).thenReturn(Optional.of(comment));

        ResponseEntity<?> response =
                adminController.restoreForumComment(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(comment.isActive());

        verify(commentRepo).save(comment);
    }

    // ==========================================
    // 5. RESTORE FORUM POST
    // ==========================================

    @Test
    void restoreForumPost_ShouldMakePostVisible_WhenPostIsHidden() {
        ForumPost post = new ForumPost();
        post.setPostId(1);
        post.setStatus(ViewStatus.HIDDEN);

        when(forumPostRepo.findById(1)).thenReturn(Optional.of(post));

        ResponseEntity<?> response = adminController.restoreForumPost(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(ViewStatus.VISIBLE, post.getStatus());

        verify(forumPostRepo).save(post);
    }

    @Test
    void restoreForumPost_ShouldThrowNotFound_WhenPostDoesNotExist() {
        when(forumPostRepo.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminController.restoreForumPost(99)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(forumPostRepo, never()).save(any());
    }

    // ==========================================
    // 6. RESOLVE REPORT: VIOLATION
    // ==========================================

    @Test
    void resolveReport_ShouldResolveAndHidePost_WhenViolationIsTrue() {
        Report report = new Report();
        report.setReportId(1);
        report.setResolved(false);
        report.setStudent(student);

        ForumPost post = new ForumPost();
        post.setPostId(10);
        post.setStatus(ViewStatus.VISIBLE);

        report.setForumPost(post);

        when(reportRepo.findById(1)).thenReturn(Optional.of(report));
        when(adminRepo.findById("admin01")).thenReturn(Optional.of(admin));

        ResolveReportRequest request =
                new ResolveReportRequest(true, "Nội dung vi phạm");

        ResponseEntity<?> response =
                adminController.resolveReport(1, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertTrue(report.isResolved());
        assertTrue(report.isViolation());
        assertEquals("Nội dung vi phạm", report.getAdminNote());
        assertEquals(admin, report.getHandledBy());
        assertNotNull(report.getHandleAt());

        assertEquals(ViewStatus.HIDDEN, post.getStatus());

        verify(forumPostRepo).save(post);
        verify(reportRepo).save(report);

        verify(notificationService).send(
                eq("student01"),
                eq(NotificationType.REPORT_RESOLVED_VIOLATION),
                anyString()
        );
    }

    // ==========================================
    // 7. RESOLVE REPORT: NO VIOLATION
    // ==========================================

    @Test
    void resolveReport_ShouldResolveWithoutHidingPost_WhenViolationIsFalse() {
        Report report = new Report();
        report.setReportId(2);
        report.setResolved(false);
        report.setStudent(student);

        ForumPost post = new ForumPost();
        post.setPostId(20);
        post.setStatus(ViewStatus.VISIBLE);

        report.setForumPost(post);

        when(reportRepo.findById(2)).thenReturn(Optional.of(report));
        when(adminRepo.findById("admin01")).thenReturn(Optional.of(admin));

        ResolveReportRequest request =
                new ResolveReportRequest(false, "Nội dung không vi phạm");

        ResponseEntity<?> response =
                adminController.resolveReport(2, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertTrue(report.isResolved());
        assertFalse(report.isViolation());
        assertEquals("Nội dung không vi phạm", report.getAdminNote());
        assertEquals(ViewStatus.VISIBLE, post.getStatus());

        verify(forumPostRepo, never()).save(any());
        verify(reportRepo).save(report);

        verify(notificationService).send(
                eq("student01"),
                eq(NotificationType.REPORT_RESOLVED_NO_VIOLATION),
                anyString()
        );
    }

    // ==========================================
    // 8. RESOLVE REPORT: NOT FOUND
    // ==========================================

    @Test
    void resolveReport_ShouldThrowNotFound_WhenReportDoesNotExist() {
        when(reportRepo.findById(99)).thenReturn(Optional.empty());

        ResolveReportRequest request =
                new ResolveReportRequest(true, "Vi phạm");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminController.resolveReport(99, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    // ==========================================
    // 9. RESOLVE REPORT: ALREADY RESOLVED
    // ==========================================

    @Test
    void resolveReport_ShouldThrowBadRequest_WhenReportAlreadyResolved() {
        Report report = new Report();
        report.setReportId(1);
        report.setResolved(true);

        when(reportRepo.findById(1)).thenReturn(Optional.of(report));

        ResolveReportRequest request =
                new ResolveReportRequest(true, "Vi phạm");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminController.resolveReport(1, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(adminRepo);
    }

    // ==========================================
    // 10. RESOLVE REPORT: UNAUTHORIZED
    // ==========================================

    @Test
    void resolveReport_ShouldThrowUnauthorized_WhenNotAuthenticated() {
        Report report = new Report();
        report.setReportId(1);
        report.setResolved(false);

        when(reportRepo.findById(1)).thenReturn(Optional.of(report));

        SecurityContextHolder.clearContext();

        ResolveReportRequest request =
                new ResolveReportRequest(true, "Vi phạm");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminController.resolveReport(1, request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verifyNoInteractions(adminRepo);
    }

    // ==========================================
    // 11. RESOLVE REPORT: FORBIDDEN
    // ==========================================

    @Test
    void resolveReport_ShouldThrowForbidden_WhenAdminNotFound() {
        Report report = new Report();
        report.setReportId(1);
        report.setResolved(false);

        when(reportRepo.findById(1)).thenReturn(Optional.of(report));
        when(adminRepo.findById("admin01")).thenReturn(Optional.empty());

        ResolveReportRequest request =
                new ResolveReportRequest(true, "Vi phạm");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminController.resolveReport(1, request)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        verify(reportRepo, never()).save(any());
    }
}
