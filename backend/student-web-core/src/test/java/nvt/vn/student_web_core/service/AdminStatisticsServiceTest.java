package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.payload.admin.StatisticsDashboardDTO;
import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Role;
import nvt.vn.student_web_core.model.ViewStatus;
import nvt.vn.student_web_core.repository.CommentRepo;
import nvt.vn.student_web_core.repository.ForumPostRepo;
import nvt.vn.student_web_core.repository.ReportRepo;
import nvt.vn.student_web_core.repository.RequestRepo;
import nvt.vn.student_web_core.repository.UserRepo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminStatisticsServiceTest {

    @Mock
    private UserRepo userRepo;

    @Mock
    private RequestRepo requestRepo;

    @Mock
    private ForumPostRepo forumPostRepo;

    @Mock
    private CommentRepo commentRepo;

    @Mock
    private ReportRepo reportRepo;

    @InjectMocks
    private AdminStatisticsService adminStatisticsService;

    private LocalDate fromDate;
    private LocalDate toDate;

    @BeforeEach
    void setUp() {
        fromDate = LocalDate.of(2026, 1, 1);
        toDate = LocalDate.of(2026, 1, 31);
    }

    // =========================================================
    // TEST 1: Lấy thống kê không giới hạn ngày
    // =========================================================

    @Test
    void getDashboard_withoutDateRange_returnsStatistics() {

        // Arrange: User statistics
        when(userRepo.count()).thenReturn(100L);

        when(userRepo.countByRole(Role.STUDENT)).thenReturn(80L);
        when(userRepo.countByRole(Role.STAFF)).thenReturn(15L);
        when(userRepo.countByRole(Role.ADMIN)).thenReturn(5L);

        when(userRepo.countByStatus(AccountStatus.ACTIVE)).thenReturn(90L);
        when(userRepo.countByStatus(AccountStatus.LOCKED)).thenReturn(10L);

        // Arrange: Request statistics
        when(requestRepo.countAllByStatus()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"PENDING", 10L},
                        new Object[]{"RESOLVED", 20L}
                )
        );

        when(requestRepo.countAllByDepartment()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"CNTT", 15L},
                        new Object[]{"QTKD", 15L}
                )
        );

        // Arrange: Forum post statistics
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

        // Arrange: Monthly statistics
        when(requestRepo.countMonthlyRequests()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"2026-01", 10L}
                )
        );

        when(forumPostRepo.countMonthlyPosts()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"2026-01", 5L}
                )
        );

        when(commentRepo.countMonthlyComments()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"2026-01", 20L}
                )
        );

        // Act
        StatisticsDashboardDTO result =
                adminStatisticsService.getDashboard(null, null);

        // Assert: Overview
        assertNotNull(result);

        assertEquals(100L, result.overview().totalUsers());
        assertEquals(80L, result.overview().students());
        assertEquals(15L, result.overview().staffs());
        assertEquals(5L, result.overview().admins());

        assertEquals(90L, result.overview().activeUsers());
        assertEquals(10L, result.overview().lockedUsers());

        assertEquals(30L, result.overview().totalRequests());
        assertEquals(35L, result.overview().totalPosts());
        assertEquals(50L, result.overview().totalComments());
        assertEquals(15L, result.overview().totalReports());

        // Assert: Forum statistics
        assertEquals(30L, result.forum().visiblePosts());
        assertEquals(5L, result.forum().hiddenPosts());
        assertEquals(45L, result.forum().activeComments());

        // Assert: Report statistics
        assertEquals(8L, result.reports().postReports());
        assertEquals(7L, result.reports().commentReports());
        assertEquals(10L, result.reports().resolved());
        assertEquals(5L, result.reports().pending());

        // Assert: Monthly activities
        assertNotNull(result.monthlyActivities());
        assertEquals(1, result.monthlyActivities().size());

        assertEquals(
                "2026-01",
                result.monthlyActivities().get(0).month()
        );

        assertEquals(
                10L,
                result.monthlyActivities().get(0).requests()
        );

        assertEquals(
                5L,
                result.monthlyActivities().get(0).posts()
        );

        assertEquals(
                20L,
                result.monthlyActivities().get(0).comments()
        );

        // Assert: Department statistics
        assertEquals(2, result.departments().size());

        // Assert: Request status statistics
        assertEquals(2, result.requestStatuses().size());
    }

    // =========================================================
    // TEST 2: Lấy thống kê trong khoảng thời gian
    // =========================================================

    @Test
    void getDashboard_withDateRange_usesDateFilteredRepositories() {

        // Arrange
        LocalDateTime from = fromDate.atStartOfDay();

        LocalDateTime to = toDate
                .plusDays(1)
                .atStartOfDay()
                .minusNanos(1);

        // Request statistics
        when(requestRepo.countByStatusBetween(from, to)).thenReturn(
                List.<Object[]>of(
                        new Object[]{"PENDING", 4L},
                        new Object[]{"RESOLVED", 6L}
                )
        );

        when(requestRepo.countByDepartmentBetween(from, to)).thenReturn(
                List.<Object[]>of(
                        new Object[]{"CNTT", 10L}
                )
        );

        // Forum post statistics
        when(forumPostRepo.countByStatusBetween(from, to)).thenReturn(
                List.<Object[]>of(
                        new Object[]{ViewStatus.VISIBLE, 12L},
                        new Object[]{ViewStatus.HIDDEN, 3L}
                )
        );

        // Comment statistics
        when(commentRepo.countCreatedBetween(from, to)).thenReturn(20L);
        when(commentRepo.countActiveBetween(from, to)).thenReturn(18L);

        // Report statistics
        when(reportRepo.countPostReportsBetween(from, to)).thenReturn(5L);
        when(reportRepo.countCommentReportsBetween(from, to)).thenReturn(3L);
        when(reportRepo.countResolvedBetween(from, to)).thenReturn(6L);
        when(reportRepo.countPendingBetween(from, to)).thenReturn(2L);

        // Monthly statistics
        when(requestRepo.countMonthlyRequestsBetween(from, to)).thenReturn(
                List.<Object[]>of(
                        new Object[]{"2026-01", 10L}
                )
        );

        when(forumPostRepo.countMonthlyPostsBetween(from, to)).thenReturn(
                List.<Object[]>of(
                        new Object[]{"2026-01", 15L}
                )
        );

        when(commentRepo.countMonthlyCommentsBetween(from, to)).thenReturn(
                List.<Object[]>of(
                        new Object[]{"2026-01", 20L}
                )
        );

        // Act
        StatisticsDashboardDTO result =
                adminStatisticsService.getDashboard(fromDate, toDate);

        // Assert
        assertNotNull(result);

        assertEquals(10L, result.overview().totalRequests());
        assertEquals(15L, result.overview().totalPosts());
        assertEquals(20L, result.overview().totalComments());
        assertEquals(8L, result.overview().totalReports());

        assertEquals(12L, result.forum().visiblePosts());
        assertEquals(3L, result.forum().hiddenPosts());
        assertEquals(18L, result.forum().activeComments());

        assertEquals(5L, result.reports().postReports());
        assertEquals(3L, result.reports().commentReports());
        assertEquals(6L, result.reports().resolved());
        assertEquals(2L, result.reports().pending());

        // Verify date range được truyền đúng xuống repository
        verify(requestRepo).countByStatusBetween(from, to);
        verify(requestRepo).countByDepartmentBetween(from, to);

        verify(forumPostRepo).countByStatusBetween(from, to);

        verify(commentRepo).countCreatedBetween(from, to);
        verify(commentRepo).countActiveBetween(from, to);

        verify(reportRepo).countPostReportsBetween(from, to);
        verify(reportRepo).countCommentReportsBetween(from, to);
        verify(reportRepo).countResolvedBetween(from, to);
        verify(reportRepo).countPendingBetween(from, to);
    }

    // =========================================================
    // TEST 3: Chỉ truyền ngày bắt đầu
    // =========================================================

    @Test
    void getDashboard_onlyFromDate_throwsException() {

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsService.getDashboard(fromDate, null)
        );

        assertEquals(
                "Phải chọn đầy đủ ngày bắt đầu và ngày kết thúc.",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepo,
                requestRepo,
                forumPostRepo,
                commentRepo,
                reportRepo
        );
    }

    // =========================================================
    // TEST 4: Chỉ truyền ngày kết thúc
    // =========================================================

    @Test
    void getDashboard_onlyToDate_throwsException() {

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsService.getDashboard(null, toDate)
        );

        assertEquals(
                "Phải chọn đầy đủ ngày bắt đầu và ngày kết thúc.",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepo,
                requestRepo,
                forumPostRepo,
                commentRepo,
                reportRepo
        );
    }

    // =========================================================
    // TEST 5: Ngày bắt đầu lớn hơn ngày kết thúc
    // =========================================================

    @Test
    void getDashboard_fromDateAfterToDate_throwsException() {

        // Arrange
        LocalDate invalidFromDate = LocalDate.of(2026, 2, 1);
        LocalDate invalidToDate = LocalDate.of(2026, 1, 1);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsService.getDashboard(
                        invalidFromDate,
                        invalidToDate
                )
        );

        assertEquals(
                "Ngày bắt đầu không được lớn hơn ngày kết thúc.",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepo,
                requestRepo,
                forumPostRepo,
                commentRepo,
                reportRepo
        );
    }
}