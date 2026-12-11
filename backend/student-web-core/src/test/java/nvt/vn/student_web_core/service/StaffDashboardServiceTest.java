package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.staff.StaffDashboardDto.Dashboard;
import nvt.vn.student_web_core.repository.DocumentRepo;
import nvt.vn.student_web_core.repository.RequestRepo;
import nvt.vn.student_web_core.repository.StaffRepo;
import nvt.vn.student_web_core.repository.StudyResourceRepo;
import nvt.vn.student_web_core.util.AuthUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffDashboardServiceTest {

    @Mock private RequestRepo requestRepo;
    @Mock private StaffRepo staffRepo;
    @Mock private DocumentRepo documentRepo;
    @Mock private StudyResourceRepo studyResourceRepo;
    @Mock private AuthUtil authUtil;
    @InjectMocks private StaffDashboardService service;

    @Test
    void testGet_whenStaffDoesNotExist_throwsForbiddenAndUsesExactMessage() {
        Staff login = new Staff();
        login.setUserId("missing");
        when(authUtil.loggedInUser()).thenReturn(login);
        when(staffRepo.findById("missing")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.get());

        assertEquals("Không tìm thấy nhân viên", ex.getReason());
        assertEquals(403, ex.getStatusCode().value());
        verify(requestRepo, never()).searchPendingForDepartment(anyString(), anyString());
    }

    @Test
    void testGet_whenStaffHasNoDepartment_throwsForbiddenAndUsesExactMessage() {
        Staff login = new Staff();
        login.setUserId("staff1");
        login.setDepartment(null);
        when(authUtil.loggedInUser()).thenReturn(login);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(login));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.get());

        assertEquals("Tài khoản chưa thuộc đơn vị nào", ex.getReason());
        assertEquals(403, ex.getStatusCode().value());
        verify(documentRepo, never()).findAllByDepartment(anyString());
    }

    @Test
    void testGet_whenDashboardDataExists_returnsPendingProcessingSupportingClosedAndRecentPending() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nguyen Van Staff");
        staff.setDepartment(department);

        Student student = new Student();
        student.setUserId("student1");
        student.setFullName("Nguyen Van Sinh Vien");

        Request pendingMine = new Request();
        pendingMine.setRequestId(1);
        pendingMine.setSubject("Yêu cầu của tôi");
        pendingMine.setCreatedAt(LocalDateTime.now().minusHours(1));
        pendingMine.setStudent(student);
        pendingMine.setToDepartment(department);

        Request pendingInvited = new Request();
        pendingInvited.setRequestId(2);
        pendingInvited.setSubject("Yêu cầu hỗ trợ");
        pendingInvited.setCreatedAt(LocalDateTime.now().minusHours(2));
        pendingInvited.setStudent(student);
        Department other = new Department();
        other.setDepartmentId("DT");
        pendingInvited.setToDepartment(other);

        Request acceptedMine = new Request();
        acceptedMine.setToDepartment(department);
        Request acceptedSupport = new Request();
        Department otherAccepted = new Department();
        otherAccepted.setDepartmentId("DT");
        acceptedSupport.setToDepartment(otherAccepted);
        Request closedMine = new Request();
        closedMine.setToDepartment(department);

        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(requestRepo.searchPendingForDepartment("CNTT", "%%"))
                .thenReturn(new ArrayList<>(List.of(pendingMine, pendingInvited)));
        when(requestRepo.searchConversationsForDepartment("CNTT", List.of(RequestStatus.ACCEPTED), "%%"))
                .thenReturn(List.of(acceptedMine, acceptedSupport));
        when(requestRepo.searchConversationsForDepartment("CNTT", List.of(RequestStatus.CLOSED), "%%"))
                .thenReturn(List.of(closedMine));
        when(documentRepo.findAllByDepartment("CNTT")).thenReturn(List.of(new Document(), new Document()));
        when(studyResourceRepo.findAllByStaff("staff1")).thenReturn(List.of(new StudyResource()));
        when(requestRepo.findByDepartmentCreatedSince(eq("CNTT"), any(LocalDateTime.class))).thenReturn(List.of());

        Dashboard result = service.get();

        assertEquals("Nguyen Van Staff", result.staffName());
        assertEquals("Công nghệ thông tin", result.departmentName());
        assertEquals(2, result.counts().pending());
        assertEquals(1, result.counts().invitedPending());
        assertEquals(1, result.counts().processing());
        assertEquals(1, result.counts().supporting());
        assertEquals(1, result.counts().closed());
        assertEquals(2, result.counts().documents());
        assertEquals(1, result.counts().studyResources());
        assertEquals(2, result.recentPending().size());
        assertEquals(7, result.weekly().size());
    }
}
