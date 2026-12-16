package nvt.vn.student_web_core.controller.staff;

import nvt.vn.student_web_core.service.StaffStatisticsService;
import nvt.vn.student_web_core.service.StaffStatisticsService.StatsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffStatisticsControllerTest {

    @Mock private StaffStatisticsService statisticsService;
    @InjectMocks private StaffStatisticsController controller;

    static Stream<Arguments> statisticGroups() {
        return Stream.of(
                Arguments.of("messages"),
                Arguments.of("documents"),
                Arguments.of("study"),
                Arguments.of("forum")
        );
    }

    @ParameterizedTest(name = "group={0}")
    @MethodSource("statisticGroups")
    void testGetStatistics_whenValidGroup_delegatesAndReturnsOk(String group) {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 10);
        ResponseEntity<?> response = controller.getStatistics(group, from, to);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNull(response.getBody());
        switch (group) {
            case "messages" -> verify(statisticsService).messages(from, to);
            case "documents" -> verify(statisticsService).documents(from, to);
            case "study" -> verify(statisticsService).study(from, to);
            case "forum" -> verify(statisticsService).forum(from, to);
            default -> throw new AssertionError("Unexpected group");
        }
    }

    @Test
    void testGetStatistics_whenGroupIsInvalid_returnsBadRequestWithExactMessage() {
        ResponseEntity<?> response = controller.getStatistics("unknown", null, null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(Map.of("message", "Nhóm thống kê không hợp lệ"), response.getBody());
        verifyNoInteractions(statisticsService);
    }

    @Test
    void testGetStatistics_whenServiceThrowsStatsException_returnsServiceStatusAndMessage() {
        when(statisticsService.documents(null, null)).thenThrow(
                new StatsException(HttpStatus.BAD_REQUEST, "Khoảng thời gian không hợp lệ"));

        ResponseEntity<?> response = controller.getStatistics("documents", null, null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(Map.of("message", "Khoảng thời gian không hợp lệ"), response.getBody());
        verify(statisticsService).documents(null, null);
    }
}
