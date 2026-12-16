
package nvt.vn.student_web_core.controller.admin;

import nvt.vn.student_web_core.payload.admin.StatisticsDashboardDTO;
import nvt.vn.student_web_core.service.AdminStatisticsPdfService;
import nvt.vn.student_web_core.service.AdminStatisticsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminStatisticsControllerTest {

    @Mock
    private AdminStatisticsPdfService statisticsPdfService;

    @Mock
    private AdminStatisticsService statisticsService;

    @InjectMocks
    private AdminStatisticsController adminStatisticsController;

    private LocalDate fromDate;
    private LocalDate toDate;

    @BeforeEach
    void setUp() {
        fromDate = LocalDate.of(2026, 1, 1);
        toDate = LocalDate.of(2026, 1, 31);
    }

    // =========================================================
    // TEST 1: Export PDF thành công, không lọc ngày
    // =========================================================

    @Test
    void exportPdf_withoutDateRange_returnsPdfSuccessfully() {

        // Arrange
        byte[] expectedPdf = new byte[]{1, 2, 3, 4};

        when(statisticsPdfService.generate(null, null))
                .thenReturn(expectedPdf);

        // Act
        ResponseEntity<byte[]> response =
                adminStatisticsController.exportPdf(null, null);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertArrayEquals(expectedPdf, response.getBody());

        assertEquals(
                MediaType.APPLICATION_PDF,
                response.getHeaders().getContentType()
        );

        assertEquals(
                "attachment; filename=admin-statistics.pdf",
                response.getHeaders().getFirst(
                        HttpHeaders.CONTENT_DISPOSITION
                )
        );

        verify(statisticsPdfService).generate(null, null);
    }

    // =========================================================
    // TEST 2: Export PDF thành công, có lọc ngày
    // =========================================================

    @Test
    void exportPdf_withDateRange_returnsPdfSuccessfully() {

        // Arrange
        byte[] expectedPdf = new byte[]{10, 20, 30};

        when(statisticsPdfService.generate(fromDate, toDate))
                .thenReturn(expectedPdf);

        // Act
        ResponseEntity<byte[]> response =
                adminStatisticsController.exportPdf(fromDate, toDate);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertArrayEquals(expectedPdf, response.getBody());

        assertEquals(
                MediaType.APPLICATION_PDF,
                response.getHeaders().getContentType()
        );

        verify(statisticsPdfService).generate(fromDate, toDate);
    }

    // =========================================================
    // TEST 3: Chỉ truyền ngày bắt đầu khi export PDF
    // =========================================================

    @Test
    void exportPdf_onlyFromDate_returnsBadRequest() {

        // Act
        ResponseEntity<byte[]> response =
                adminStatisticsController.exportPdf(fromDate, null);

        // Assert
        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNull(response.getBody());

        verifyNoInteractions(statisticsPdfService);
    }

    // =========================================================
    // TEST 4: Chỉ truyền ngày kết thúc khi export PDF
    // =========================================================

    @Test
    void exportPdf_onlyToDate_returnsBadRequest() {

        // Act
        ResponseEntity<byte[]> response =
                adminStatisticsController.exportPdf(null, toDate);

        // Assert
        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNull(response.getBody());

        verifyNoInteractions(statisticsPdfService);
    }

    // =========================================================
    // TEST 5: Ngày bắt đầu lớn hơn ngày kết thúc khi export PDF
    // =========================================================

    @Test
    void exportPdf_fromDateAfterToDate_returnsBadRequest() {

        // Arrange
        LocalDate invalidFromDate = LocalDate.of(2026, 2, 1);
        LocalDate invalidToDate = LocalDate.of(2026, 1, 1);

        // Act
        ResponseEntity<byte[]> response =
                adminStatisticsController.exportPdf(
                        invalidFromDate,
                        invalidToDate
                );

        // Assert
        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNull(response.getBody());

        verifyNoInteractions(statisticsPdfService);
    }

    // =========================================================
    // TEST 6: Lấy dashboard thành công, không lọc ngày
    // =========================================================

    @Test
    void getDashboard_withoutDateRange_returnsDashboardSuccessfully() {

        // Arrange
        StatisticsDashboardDTO expectedResult =
                new StatisticsDashboardDTO(
                        new StatisticsDashboardDTO.Overview(
                                100, 80, 15, 5,
                                90, 10, 50, 30, 200, 20
                        ),
                        List.of(
                                new StatisticsDashboardDTO.StatusStat(
                                        "PENDING", 10
                                )
                        ),
                        List.of(
                                new StatisticsDashboardDTO.DepartmentStat(
                                        "CNTT", 20
                                )
                        ),
                        List.of(
                                new StatisticsDashboardDTO.MonthlyStat(
                                        "2026-01", 10, 5, 20
                                )
                        ),
                        new StatisticsDashboardDTO.ForumStat(
                                25, 5, 100
                        ),
                        new StatisticsDashboardDTO.ReportStat(
                                12, 8, 15, 5
                        )
                );

        when(statisticsService.getDashboard(null, null))
                .thenReturn(expectedResult);

        // Act
        ResponseEntity<StatisticsDashboardDTO> response =
                adminStatisticsController.getDashboard(null, null);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertSame(expectedResult, response.getBody());

        assertEquals(
                100,
                response.getBody().overview().totalUsers()
        );

        assertEquals(
                50,
                response.getBody().overview().totalRequests()
        );

        verify(statisticsService).getDashboard(null, null);
    }

    // =========================================================
    // TEST 7: Lấy dashboard thành công, có lọc ngày
    // =========================================================

    @Test
    void getDashboard_withDateRange_returnsDashboardSuccessfully() {

        // Arrange
        StatisticsDashboardDTO expectedResult =
                new StatisticsDashboardDTO(
                        new StatisticsDashboardDTO.Overview(
                                100, 80, 15, 5,
                                90, 10, 20, 10, 50, 8
                        ),
                        List.of(),
                        List.of(),
                        List.of(),
                        new StatisticsDashboardDTO.ForumStat(
                                8, 2, 25
                        ),
                        new StatisticsDashboardDTO.ReportStat(
                                5, 3, 6, 2
                        )
                );

        when(statisticsService.getDashboard(fromDate, toDate))
                .thenReturn(expectedResult);

        // Act
        ResponseEntity<StatisticsDashboardDTO> response =
                adminStatisticsController.getDashboard(
                        fromDate,
                        toDate
                );

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertSame(expectedResult, response.getBody());

        assertEquals(
                20,
                response.getBody().overview().totalRequests()
        );

        verify(statisticsService).getDashboard(fromDate, toDate);
    }

    // =========================================================
    // TEST 8: Dashboard chỉ truyền ngày bắt đầu
    // =========================================================

    @Test
    void getDashboard_onlyFromDate_callsServiceAndReturnsItsResult() {

        // Arrange
        when(statisticsService.getDashboard(fromDate, null))
                .thenThrow(
                        new IllegalArgumentException(
                                "Phải chọn đầy đủ ngày bắt đầu và ngày kết thúc."
                        )
                );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsController.getDashboard(
                        fromDate,
                        null
                )
        );

        verify(statisticsService).getDashboard(fromDate, null);
    }

    // =========================================================
    // TEST 9: Dashboard chỉ truyền ngày kết thúc
    // =========================================================

    @Test
    void getDashboard_onlyToDate_callsServiceAndReturnsItsResult() {

        // Arrange
        when(statisticsService.getDashboard(null, toDate))
                .thenThrow(
                        new IllegalArgumentException(
                                "Phải chọn đầy đủ ngày bắt đầu và ngày kết thúc."
                        )
                );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsController.getDashboard(
                        null,
                        toDate
                )
        );

        verify(statisticsService).getDashboard(null, toDate);
    }

    // =========================================================
    // TEST 10: Dashboard có ngày bắt đầu lớn hơn ngày kết thúc
    // =========================================================

    @Test
    void getDashboard_fromDateAfterToDate_callsServiceAndReturnsItsResult() {

        // Arrange
        LocalDate invalidFromDate = LocalDate.of(2026, 2, 1);
        LocalDate invalidToDate = LocalDate.of(2026, 1, 1);

        when(statisticsService.getDashboard(
                invalidFromDate,
                invalidToDate
        )).thenThrow(
                new IllegalArgumentException(
                        "Ngày bắt đầu không được lớn hơn ngày kết thúc."
                )
        );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> adminStatisticsController.getDashboard(
                        invalidFromDate,
                        invalidToDate
                )
        );

        verify(statisticsService).getDashboard(
                invalidFromDate,
                invalidToDate
        );
    }
}
