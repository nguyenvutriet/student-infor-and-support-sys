package nvt.vn.student_web_core.controller.staff;

import nvt.vn.student_web_core.payload.staff.StaffDashboardDto.*;
import nvt.vn.student_web_core.service.StaffDashboardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffDashboardControllerTest {

    @Mock private StaffDashboardService dashboardService;
    @InjectMocks private StaffDashboardController controller;

    @Test
    void testGet_whenCalled_delegatesAndReturnsDashboard() {
        Dashboard expected = new Dashboard("Staff", "CNTT",
                new Counts(0, 0, 0, 0, 0, 0, 0), java.util.List.of(), java.util.List.of());
        when(dashboardService.get()).thenReturn(expected);

        Dashboard result = controller.get();

        assertSame(expected, result);
        verify(dashboardService).get();
    }
}
