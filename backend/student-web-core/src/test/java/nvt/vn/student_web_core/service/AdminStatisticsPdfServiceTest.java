
package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.repository.*;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminStatisticsPdfServiceTest {

    @Mock
    private UserRepo userRepo;

    @Mock
    private RequestRepo requestRepo;

    @Mock
    private DepartmentRepo departmentRepo;

    @Mock
    private ForumPostRepo forumPostRepo;

    @Mock
    private CommentRepo commentRepo;

    @Mock
    private ReportRepo reportRepo;

    @InjectMocks
    private AdminStatisticsPdfService adminStatisticsPdfService;

    private LocalDate fromDate;
    private LocalDate toDate;

    // =========================================================
    // SETUP
    // =========================================================

    @BeforeEach
    void setUp() {
        fromDate = LocalDate.of(2026, 1, 1);
        toDate = LocalDate.of(2026, 1, 31);

        // Các mock dùng chung, có thể không được sử dụng ở một số test.
        lenient().when(userRepo.count()).thenReturn(100L);

        lenient().when(userRepo.countByRole(Role.STUDENT))
                .thenReturn(80L);

        lenient().when(userRepo.countByRole(Role.STAFF))
                .thenReturn(15L);

        lenient().when(userRepo.countByRole(Role.ADMIN))
                .thenReturn(5L);

        lenient().when(userRepo.countByStatus(AccountStatus.ACTIVE))
                .thenReturn(90L);

        lenient().when(userRepo.countByStatus(AccountStatus.LOCKED))
                .thenReturn(10L);
    }

    // =========================================================
    // TEST 1: Xuất PDF thành công, toàn bộ thời gian
    // =========================================================

    @Test
    void generate_withoutDateRange_returnsValidPdf() throws IOException {

        // Arrange: Request statistics
        when(requestRepo.countAllByStatus()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"PENDING", 10L},
                        new Object[]{"ACCEPTED", 20L},
                        new Object[]{"CLOSED", 5L}
                )
        );

        when(requestRepo.countAllByDepartment()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"CNTT", 15L},
                        new Object[]{"QTKD", 10L}
                )
        );

        // Arrange: Forum statistics
        when(forumPostRepo.countAllByStatus()).thenReturn(
                List.<Object[]>of(
                        new Object[]{ViewStatus.VISIBLE, 30L},
                        new Object[]{ViewStatus.HIDDEN, 5L}
                )
        );

        // Arrange: Comment statistics
        when(commentRepo.count()).thenReturn(50L);
        when(commentRepo.countByIsActiveTrue()).thenReturn(45L);

        // Arrange: Report statistics
        when(reportRepo.countPostReports()).thenReturn(8L);
        when(reportRepo.countCommentReports()).thenReturn(7L);
        when(reportRepo.countResolved()).thenReturn(10L);
        when(reportRepo.countPending()).thenReturn(5L);

        // Act
        byte[] pdf = adminStatisticsPdfService.generate(null, null);

        // Assert
        assertNotNull(pdf);
        assertTrue(pdf.length > 0);

        assertEquals("%PDF", new String(pdf, 0, 4));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertFalse(document.isEncrypted());
            assertEquals(6, document.getNumberOfPages());
        }

        // Verify UserRepo
        verify(userRepo).count();
        verify(userRepo).countByRole(Role.STUDENT);
        verify(userRepo).countByRole(Role.STAFF);
        verify(userRepo).countByRole(Role.ADMIN);

        verify(userRepo).countByStatus(AccountStatus.ACTIVE);
        verify(userRepo).countByStatus(AccountStatus.LOCKED);

        // Verify RequestRepo
        verify(requestRepo).countAllByStatus();
        verify(requestRepo).countAllByDepartment();

        // Verify ForumPostRepo
        verify(forumPostRepo).countAllByStatus();

        // Verify CommentRepo
        verify(commentRepo).count();
        verify(commentRepo).countByIsActiveTrue();

        // Verify ReportRepo
        verify(reportRepo).countPostReports();
        verify(reportRepo).countCommentReports();
        verify(reportRepo).countResolved();
        verify(reportRepo).countPending();

        // Không gọi truy vấn lọc ngày
        verify(departmentRepo, never()).findAll();
    }

    // =========================================================
    // TEST 2: Xuất PDF thành công, có lọc ngày
    // =========================================================

    @Test
    void generate_withDateRange_returnsValidPdf() throws IOException {

        // Arrange
        LocalDateTime from = fromDate.atStartOfDay();

        LocalDateTime to = toDate
                .plusDays(1)
                .atStartOfDay()
                .minusNanos(1);

        // Request statistics
        when(requestRepo.countCreatedBetween(from, to))
                .thenReturn(20L);

        when(requestRepo.countByStatusBetween(
                any(RequestStatus.class),
                eq(from),
                eq(to)
        )).thenReturn(4L);

        // Department statistics
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");

        when(departmentRepo.findAll())
                .thenReturn(List.of(department));

        when(requestRepo.countByDepartmentBetween(
                "CNTT",
                from,
                to
        )).thenReturn(10L);

        // Forum statistics
        when(forumPostRepo.countCreatedBetween(from, to))
                .thenReturn(15L);

        when(forumPostRepo.countByStatusBetween(
                ViewStatus.VISIBLE,
                from,
                to
        )).thenReturn(12L);

        when(forumPostRepo.countByStatusBetween(
                ViewStatus.HIDDEN,
                from,
                to
        )).thenReturn(3L);

        // Comment statistics
        when(commentRepo.countCreatedBetween(from, to))
                .thenReturn(30L);

        when(commentRepo.countActiveBetween(from, to))
                .thenReturn(25L);

        // Report statistics
        when(reportRepo.countPostReportsBetween(from, to))
                .thenReturn(5L);

        when(reportRepo.countCommentReportsBetween(from, to))
                .thenReturn(3L);

        when(reportRepo.countResolvedBetween(from, to))
                .thenReturn(6L);

        when(reportRepo.countPendingBetween(from, to))
                .thenReturn(2L);

        // Act
        byte[] pdf = adminStatisticsPdfService.generate(
                fromDate,
                toDate
        );

        // Assert
        assertNotNull(pdf);
        assertTrue(pdf.length > 0);

        assertEquals("%PDF", new String(pdf, 0, 4));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertFalse(document.isEncrypted());
            assertEquals(6, document.getNumberOfPages());
        }

        // Verify RequestRepo
        verify(requestRepo).countCreatedBetween(from, to);

        for (RequestStatus status : RequestStatus.values()) {
            verify(requestRepo).countByStatusBetween(
                    status,
                    from,
                    to
            );
        }

        // Verify DepartmentRepo
        verify(departmentRepo).findAll();

        verify(requestRepo).countByDepartmentBetween(
                "CNTT",
                from,
                to
        );

        // Verify ForumPostRepo
        verify(forumPostRepo).countCreatedBetween(from, to);

        verify(forumPostRepo).countByStatusBetween(
                ViewStatus.VISIBLE,
                from,
                to
        );

        verify(forumPostRepo).countByStatusBetween(
                ViewStatus.HIDDEN,
                from,
                to
        );

        // Verify CommentRepo
        verify(commentRepo).countCreatedBetween(from, to);
        verify(commentRepo).countActiveBetween(from, to);

        // Verify ReportRepo
        verify(reportRepo).countPostReportsBetween(from, to);
        verify(reportRepo).countCommentReportsBetween(from, to);
        verify(reportRepo).countResolvedBetween(from, to);
        verify(reportRepo).countPendingBetween(from, to);

        // Không gọi truy vấn thống kê toàn thời gian
        verify(requestRepo, never()).countAllByStatus();
        verify(requestRepo, never()).countAllByDepartment();

        verify(forumPostRepo, never()).countAllByStatus();

        verify(reportRepo, never()).countPostReports();
        verify(reportRepo, never()).countCommentReports();
        verify(reportRepo, never()).countResolved();
        verify(reportRepo, never()).countPending();
    }

    // =========================================================
    // TEST 3: Chỉ truyền ngày bắt đầu
    // =========================================================

    @Test
    void generate_onlyFromDate_throwsException() {

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsPdfService.generate(
                        fromDate,
                        null
                )
        );

        assertEquals(
                "Khoảng thời gian xuất báo cáo không hợp lệ",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepo,
                requestRepo,
                departmentRepo,
                forumPostRepo,
                commentRepo,
                reportRepo
        );
    }

    // =========================================================
    // TEST 4: Chỉ truyền ngày kết thúc
    // =========================================================

    @Test
    void generate_onlyToDate_throwsException() {

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsPdfService.generate(
                        null,
                        toDate
                )
        );

        assertEquals(
                "Khoảng thời gian xuất báo cáo không hợp lệ",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepo,
                requestRepo,
                departmentRepo,
                forumPostRepo,
                commentRepo,
                reportRepo
        );
    }

    // =========================================================
    // TEST 5: Ngày bắt đầu lớn hơn ngày kết thúc
    // =========================================================

    @Test
    void generate_fromDateAfterToDate_throwsException() {

        // Arrange
        LocalDate invalidFromDate = LocalDate.of(2026, 2, 1);
        LocalDate invalidToDate = LocalDate.of(2026, 1, 1);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsPdfService.generate(
                        invalidFromDate,
                        invalidToDate
                )
        );

        assertEquals(
                "Khoảng thời gian xuất báo cáo không hợp lệ",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepo,
                requestRepo,
                departmentRepo,
                forumPostRepo,
                commentRepo,
                reportRepo
        );
    }

    // =========================================================
    // TEST 6: Ngày bắt đầu bằng ngày kết thúc
    // =========================================================

    @Test
    void generate_sameFromAndToDate_returnsValidPdf() throws IOException {

        // Arrange
        LocalDate sameDate = LocalDate.of(2026, 1, 15);

        LocalDateTime from = sameDate.atStartOfDay();

        LocalDateTime to = sameDate
                .plusDays(1)
                .atStartOfDay()
                .minusNanos(1);

        // Request statistics
        when(requestRepo.countCreatedBetween(from, to))
                .thenReturn(0L);

        when(requestRepo.countByStatusBetween(
                any(RequestStatus.class),
                eq(from),
                eq(to)
        )).thenReturn(0L);

        // Department statistics
        when(departmentRepo.findAll())
                .thenReturn(List.of());

        // Forum statistics
        when(forumPostRepo.countCreatedBetween(from, to))
                .thenReturn(0L);

        when(forumPostRepo.countByStatusBetween(
                any(ViewStatus.class),
                eq(from),
                eq(to)
        )).thenReturn(0L);

        // Comment statistics
        when(commentRepo.countCreatedBetween(from, to))
                .thenReturn(0L);

        when(commentRepo.countActiveBetween(from, to))
                .thenReturn(0L);

        // Report statistics
        when(reportRepo.countPostReportsBetween(from, to))
                .thenReturn(0L);

        when(reportRepo.countCommentReportsBetween(from, to))
                .thenReturn(0L);

        when(reportRepo.countResolvedBetween(from, to))
                .thenReturn(0L);

        when(reportRepo.countPendingBetween(from, to))
                .thenReturn(0L);

        // Act
        byte[] pdf = adminStatisticsPdfService.generate(
                sameDate,
                sameDate
        );

        // Assert
        assertNotNull(pdf);
        assertTrue(pdf.length > 0);

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals(5, document.getNumberOfPages());
        }

        verify(requestRepo).countCreatedBetween(from, to);
        verify(departmentRepo).findAll();
        verify(forumPostRepo).countCreatedBetween(from, to);
        verify(commentRepo).countCreatedBetween(from, to);
    }
}
