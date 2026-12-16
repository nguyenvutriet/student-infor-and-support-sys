package nvt.vn.student_web_core.service;

import jakarta.persistence.EntityManager;
import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.staff.StaffStatisticsDto.*;
import nvt.vn.student_web_core.repository.*;
import nvt.vn.student_web_core.util.AuthUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffStatisticsServiceTest {

    @Mock private StaffRepo staffRepo;
    @Mock private RequestRepo requestRepo;
    @Mock private RequestStatusHistoryRepo historyRepo;
    @Mock private ForwardingLogRepo forwardingLogRepo;
    @Mock private SupportInvitationRepo invitationRepo;
    @Mock private DocumentRepo documentRepo;
    @Mock private StudyResourceRepo studyResourceRepo;
    @Mock private AuthUtil authUtil;
    @Mock private EntityManager em;

    @InjectMocks private StaffStatisticsService service;

    @Test
    void testDocuments_whenFromDateIsAfterToDate_throwsInvalidRangeWithoutRepositoryCall() {
        StaffStatisticsService.StatsException ex = assertThrows(
                StaffStatisticsService.StatsException.class,
                () -> service.documents(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)));

        assertEquals("Khoảng thời gian không hợp lệ, vui lòng chọn lại", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(staffRepo, never()).findById(anyString());
        verify(documentRepo, never()).countByStatusForDepartment(anyString());
    }

    @Test
    void testDocuments_whenStaffIsNotFound_throwsForbiddenAndDoesNotQueryStats() {
        LocalDate from = LocalDate.now().minusDays(1);
        Staff login = new Staff();
        login.setUserId("missing");
        when(authUtil.loggedInUser()).thenReturn(login);
        when(staffRepo.findById("missing")).thenReturn(Optional.empty());

        StaffStatisticsService.StatsException ex = assertThrows(
                StaffStatisticsService.StatsException.class,
                () -> service.documents(from, LocalDate.now()));

        assertEquals("Không tìm thấy nhân viên", ex.getMessage());
        assertEquals(403, ex.getStatus().value());
        verify(documentRepo, never()).countByStatusForDepartment(anyString());
    }

    @Test
    void testDocuments_whenStaffHasNoDepartment_throwsForbiddenAndDoesNotQueryStats() {
        Staff login = new Staff();
        login.setUserId("staff1");
        login.setDepartment(null);
        when(authUtil.loggedInUser()).thenReturn(login);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(login));

        StaffStatisticsService.StatsException ex = assertThrows(
                StaffStatisticsService.StatsException.class,
                () -> service.documents(LocalDate.now().minusDays(1), LocalDate.now()));

        assertEquals("Tài khoản chưa thuộc đơn vị nào", ex.getMessage());
        assertEquals(403, ex.getStatus().value());
        verify(documentRepo, never()).countByStatusForDepartment(anyString());
    }

    @Test
    void testDocuments_whenRangeExceeds366Days_throwsMaximumRangeError() {
        StaffStatisticsService.StatsException ex = assertThrows(
                StaffStatisticsService.StatsException.class,
                () -> service.documents(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 3)));

        assertEquals("Chỉ xem được tối đa 1 năm mỗi lần", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(authUtil, never()).loggedInUser();
    }

    @Test
    void testDocuments_withStatusCountsAndCreatedDocuments_returnsCapturedTotalsAndItems() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        Document visible = new Document();
        visible.setDocId(1);
        visible.setDocNumber("01/QD");
        visible.setTitle("Quyết định");
        visible.setStatus(ViewStatus.VISIBLE);
        visible.setCreateAt(today.atStartOfDay().plusHours(1));

        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(documentRepo.countByStatusForDepartment("CNTT")).thenReturn(List.of(
                new Object[]{ViewStatus.VISIBLE, 3L},
                new Object[]{ViewStatus.HIDDEN, 2L}));
        when(documentRepo.findByDepartmentCreatedBetween(eq("CNTT"), any(), any()))
                .thenReturn(List.of(visible));

        DocumentStats result = service.documents(today.minusDays(1), today);

        assertEquals(5, result.total());
        assertEquals(3, result.visible());
        assertEquals(2, result.hidden());
        assertEquals(1, result.newInPeriod());
        assertEquals(1, result.items().size());
        assertEquals("01/QD", result.items().get(0).docNumber());
        assertFalse(result.empty());
    }

    @Test
    void testStudy_withMixedResourceTypesAndVisibility_returnsSeparateTotals() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(studyResourceRepo.countByDepartment("CNTT")).thenReturn(List.of(
                new Object[]{ResourceType.EXAM, ViewStatus.VISIBLE, 2L},
                new Object[]{ResourceType.EXAM, ViewStatus.HIDDEN, 1L},
                new Object[]{ResourceType.DOCUMENT, ViewStatus.VISIBLE, 4L},
                new Object[]{ResourceType.DOCUMENT, ViewStatus.HIDDEN, 3L}));

        StudyResource exam = new StudyResource();
        exam.setResourceId(1);
        exam.setTitle("Đề thi");
        exam.setResourceType(ResourceType.EXAM);
        exam.setStatus(ViewStatus.VISIBLE);
        exam.setCreateAt(today.atStartOfDay());
        when(studyResourceRepo.findByDepartmentCreatedBetween(eq("CNTT"), any(), any()))
                .thenReturn(List.of(exam));

        StudyStats result = service.study(today.minusDays(1), today);

        assertEquals(3, result.totalExams());
        assertEquals(7, result.totalDocuments());
        assertEquals(2, result.examsVisible());
        assertEquals(1, result.examsHidden());
        assertEquals(4, result.docsVisible());
        assertEquals(3, result.docsHidden());
        assertEquals(1, result.newInPeriod());
        assertEquals("EXAM", result.items().get(0).type());
    }

    @Test
    void testMessages_withRequestsInAllStatuses_returnsStatusCountsAndEmptyFalse() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        LocalDateTime eventTime = today.atStartOfDay().plusHours(2);

        Request pending = request(10, department, RequestStatus.PENDING);
        Request processing = request(11, department, RequestStatus.ACCEPTED);
        Request closed = request(12, department, RequestStatus.CLOSED);
        Request rejected = request(13, department, RequestStatus.REJECTED);

        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(historyRepo.requestsCreatedTo(eq("Tạo yêu cầu"), eq("Công nghệ thông tin"), any(), any()))
                .thenReturn(List.of(
                        new Object[]{10, eventTime}, new Object[]{11, eventTime},
                        new Object[]{12, eventTime}, new Object[]{13, eventTime}));
        when(forwardingLogRepo.forwardedTo(eq("CNTT"), any(), any())).thenReturn(List.of());
        when(requestRepo.findAllById(any())).thenReturn(List.of(pending, processing, closed, rejected));
        when(forwardingLogRepo.countForwardedFrom(eq("CNTT"), any(), any())).thenReturn(2L);
        when(invitationRepo.countInvited(eq("CNTT"), any(), any())).thenReturn(3L);
        when(historyRepo.findByActionAndDepartment(eq("Đóng trao đổi"), eq("Công nghệ thông tin"), any(), any()))
                .thenReturn(List.of());

        MessageStats result = service.messages(today.minusDays(1), today);

        assertEquals(4, result.total());
        assertEquals(1, result.pending());
        assertEquals(1, result.processing());
        assertEquals(1, result.closed());
        assertEquals(1, result.rejected());
        assertEquals(2, result.forwardedOut());
        assertEquals(3, result.invited());
        assertFalse(result.empty());
    }

    @Test
    void testMessages_whenNoEventsAndNoForwardOrInvitation_returnsEmptyStats() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(historyRepo.requestsCreatedTo(anyString(), anyString(), any(), any())).thenReturn(List.of());
        when(forwardingLogRepo.forwardedTo(eq("CNTT"), any(), any())).thenReturn(List.of());
        when(forwardingLogRepo.countForwardedFrom(eq("CNTT"), any(), any())).thenReturn(0L);
        when(invitationRepo.countInvited(eq("CNTT"), any(), any())).thenReturn(0L);
        when(historyRepo.findByActionAndDepartment(anyString(), anyString(), any(), any())).thenReturn(List.of());

        MessageStats result = service.messages(today.minusDays(1), today);

        assertEquals(0, result.total());
        assertTrue(result.empty());
        assertNull(result.avgProcessMinutes());
    }

    @Test
    void testDocuments_whenPeriodHasNoDocuments_returnsEmptyStats() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(documentRepo.countByStatusForDepartment("CNTT")).thenReturn(List.of());
        when(documentRepo.findByDepartmentCreatedBetween(eq("CNTT"), any(), any())).thenReturn(List.of());

        DocumentStats result = service.documents(today.minusDays(1), today);

        assertEquals(0, result.total());
        assertTrue(result.empty());
        assertTrue(result.items().isEmpty());
    }

    @Test
    void testStudy_whenPeriodHasNoResources_returnsEmptyStats() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(studyResourceRepo.countByDepartment("CNTT")).thenReturn(List.of());
        when(studyResourceRepo.findByDepartmentCreatedBetween(eq("CNTT"), any(), any())).thenReturn(List.of());

        StudyStats result = service.study(today.minusDays(1), today);

        assertEquals(0, result.totalExams());
        assertEquals(0, result.totalDocuments());
        assertTrue(result.empty());
        assertTrue(result.items().isEmpty());
    }

    @Test
    void testForum_whenDepartmentHasNoStaff_returnsEmptyStats() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setDepartment(department);
        LocalDate today = LocalDate.now();
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(staffRepo.findByDepartment_DepartmentId("CNTT")).thenReturn(List.of());

        ForumStats result = service.forum(today.minusDays(1), today);

        assertEquals(0, result.posts());
        assertEquals(0, result.comments());
        assertEquals(0, result.reactions());
        assertEquals(0, result.reportedPosts());
        assertTrue(result.empty());
        assertTrue(result.top().isEmpty());
    }

    private Request request(int id, Department department, RequestStatus status) {
        Request request = new Request();
        request.setRequestId(id);
        request.setToDepartment(department);
        request.setStatus(status);
        return request;
    }
}
