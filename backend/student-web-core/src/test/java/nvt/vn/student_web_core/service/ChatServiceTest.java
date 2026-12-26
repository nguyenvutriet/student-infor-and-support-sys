package nvt.vn.student_web_core.service;

import nvt.vn.student_web_core.handler.ChatException;
import nvt.vn.student_web_core.model.*;
import nvt.vn.student_web_core.payload.chat.ChatDto.*;
import nvt.vn.student_web_core.repository.*;
import nvt.vn.student_web_core.util.AuthUtil;
import nvt.vn.student_web_core.websocket.ChatEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock private RequestRepo requestRepo;
    @Mock private MessageRepo messageRepo;
    @Mock private ConversationRepo conversationRepo;
    @Mock private DepartmentRepo departmentRepo;
    @Mock private StaffRepo staffRepo;
    @Mock private StudentRepo studentRepo;
    @Mock private UserRepo userRepo;
    @Mock private NotificationRepo notificationRepo;
    @Mock private ForwardingLogRepo forwardingLogRepo;
    @Mock private RequestStatusHistoryRepo historyRepo;
    @Mock private SupportInvitationRepo invitationRepo;
    @Mock private FileRepo fileRepo;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ChatEventPublisher publisher;
    @Mock private AuthUtil authUtil;

    @InjectMocks private ChatService service;

    private Student student;

    @BeforeEach
    void setUp() {
        student = new Student();
        student.setUserId("student1");
        student.setFullName("Nguyen Van Sinh Vien");
        lenient().when(authUtil.loggedInUser()).thenReturn(student);
        lenient().when(studentRepo.findById("student1")).thenReturn(Optional.of(student));
        lenient().when(messageRepo.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void testList_whenStatusIsInvalid_throwsBadRequestWithoutRequestQuery() {
        ChatException ex = assertThrows(ChatException.class,
                () -> service.list("MESSAGES", "UNKNOWN", ""));

        assertEquals("Trạng thái không hợp lệ", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(requestRepo, never()).searchForStudent(anyString(), anyList(), anyString());
    }

    @Test
    void testCreate_whenRequiredFieldsAreBlank_throwsExactBadRequestWithoutWrites() {
        CreateRequestBody body = new CreateRequestBody("CNTT", "", "Nội dung");

        ChatException ex = assertThrows(ChatException.class,
                () -> service.create(body));

        assertEquals("Vui lòng nhập đầy đủ đơn vị tiếp nhận, tiêu đề và nội dung", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(conversationRepo, never()).save(any(Conversation.class));
        verify(requestRepo, never()).save(any(Request.class));
    }

    @Test
    void testCreate_whenSubjectExceeds255Characters_throwsLengthErrorWithoutWrites() {
        CreateRequestBody body = new CreateRequestBody("CNTT", "A".repeat(256), "Nội dung");

        ChatException ex = assertThrows(ChatException.class,
                () -> service.create(body));

        assertEquals("Tiêu đề không được vượt quá 255 ký tự", ex.getMessage());
        verify(departmentRepo, never()).findById(anyString());
    }

    @Test
    void testCreate_whenDepartmentDoesNotExist_throwsNotFoundBadRequestWithoutWrites() {
        CreateRequestBody body = new CreateRequestBody("NONE", "Hỗ trợ", "Nội dung");
        when(departmentRepo.findById("NONE")).thenReturn(Optional.empty());

        ChatException ex = assertThrows(ChatException.class,
                () -> service.create(body));

        assertEquals("Đơn vị tiếp nhận không tồn tại", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(requestRepo, never()).save(any(Request.class));
    }

    @Test
    void testCreate_withValidStudentRequest_savesConversationRequestMessageAndHistory() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        CreateRequestBody body = new CreateRequestBody("CNTT", "Hỗ trợ đăng ký", "Tôi cần hỗ trợ");
        when(departmentRepo.findById("CNTT")).thenReturn(Optional.of(department));
        when(conversationRepo.save(any(Conversation.class))).thenAnswer(i -> i.getArgument(0));
        when(requestRepo.save(any(Request.class))).thenAnswer(i -> {
            Request r = i.getArgument(0);
            r.setRequestId(10);
            return r;
        });
        when(messageRepo.save(any(Message.class))).thenAnswer(i -> {
            Message m = i.getArgument(0);
            m.setMessId(20);
            return m;
        });
        when(staffRepo.findByDepartment_DepartmentId("CNTT")).thenReturn(List.of());
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());

        RequestDetail detail = service.create(body);

        ArgumentCaptor<Request> requestCaptor = ArgumentCaptor.forClass(Request.class);
        verify(requestRepo).save(requestCaptor.capture());
        assertEquals("Hỗ trợ đăng ký", requestCaptor.getValue().getSubject());
        assertEquals(RequestStatus.PENDING, requestCaptor.getValue().getStatus());
        assertEquals("CNTT", detail.departmentId());
        verify(messageRepo).save(argThat(m -> "Tôi cần hỗ trợ".equals(m.getContent())
                && m.getType() == MessageType.USER));
        verify(historyRepo).save(argThat(h -> "Tạo yêu cầu".equals(h.getAction())));
    }

    @Test
    void testSend_whenContentAndFilesAreEmpty_throwsEmptyMessageWithoutSave() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        ChatException ex = assertThrows(ChatException.class,
                () -> service.send(10, "   ", List.of()));

        assertEquals("Không thể gửi tin nhắn trống", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(messageRepo, never()).save(any(Message.class));
    }

    @Test
    void testSend_whenTextExceeds255Characters_throwsLengthErrorWithoutSave() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        try {
            service.send(10, "A".repeat(256), null);
        } catch (ChatException e) {
            assertEquals("Tin nhắn không được vượt quá 255 ký tự", e.getMessage());
            assertEquals(400, e.getStatus().value());
        }

        verify(messageRepo, never()).save(any(Message.class));
    }

    @Test
    void testSend_withValidText_savesCapturesMessageAndPublishesEvent() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ đăng ký");
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(messageRepo.save(any(Message.class))).thenAnswer(i -> {
            Message m = i.getArgument(0);
            m.setMessId(20);
            return m;
        });
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(staffRepo.findByDepartment_DepartmentId("CNTT")).thenReturn(List.of());

        MessageDto result = service.send(10, "Xin chào", null);

        assertEquals(20, result.messId());
        assertEquals("student1", result.senderId());
        assertEquals("Xin chào", result.content());
        verify(messageRepo).save(argThat(m -> "Xin chào".equals(m.getContent())
                && m.getType() == MessageType.USER));
        verify(publisher).publish(anyCollection(), argThat(e -> "MESSAGE_CREATED".equals(e.type())));
    }

    @Test
    void testDelete_whenAlreadyProcessed_throwsConflictWithoutMarkingDeleted() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.PENDING);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(historyRepo.existsByRequest_RequestIdAndStatus(10, RequestStatus.ACCEPTED)).thenReturn(true);

        ChatException ex = assertThrows(ChatException.class,
                () -> service.delete(10));

        assertEquals("Yêu cầu đã được xử lý nên không thể xóa", ex.getMessage());
        assertEquals(409, ex.getStatus().value());
        assertFalse(request.isDeleted());
        verify(publisher, never()).publish(anyCollection(), any());
    }

    @Test
    void testRecall_whenMessageIsFromAnotherConversationOrSender_throwsConflictWithoutFileDelete() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation requestConversation = new Conversation();
        requestConversation.setConId(5);
        Conversation otherConversation = new Conversation();
        otherConversation.setConId(6);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(requestConversation);
        Student other = new Student();
        other.setUserId("student2");
        Message message = new Message();
        message.setMessId(20);
        message.setConversation(otherConversation);
        message.setSender(other);
        message.setType(MessageType.USER);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(messageRepo.findById(20)).thenReturn(Optional.of(message));

        ChatException ex = assertThrows(ChatException.class,
                () -> service.recall(10, 20));

        assertEquals("Thu hồi tin nhắn không thành công", ex.getMessage());
        assertEquals(409, ex.getStatus().value());
        verify(fileRepo, never()).deleteAll(anyCollection());
        verify(cloudinaryService, never()).delete(anyString(), anyString());
    }

    @Test
    void testDepartments_sortedAndMapped() {
        Department b = new Department();
        b.setDepartmentId("B");
        b.setName("Phòng B");
        Department a = new Department();
        a.setDepartmentId("A");
        a.setName("Phòng A");
        when(departmentRepo.findAll()).thenReturn(List.of(b, a));

        var result = service.departments();

        assertEquals(List.of("A", "B"), result.stream().map(DepartmentOption::id).toList());
    }

    @Test
    void testList_forStudent_returnsRequestSummary() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setStatus(RequestStatus.PENDING);
        request.setCreatedAt(LocalDateTime.now().minusDays(1));
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.searchForStudent("student1", List.of(RequestStatus.values()), "%hỗ trợ%"))
                .thenReturn(List.of(request));
        when(historyRepo.findAcceptedRequestIds(List.of(10))).thenReturn(List.of());
        when(messageRepo.lastMessageTimes(List.of(5))).thenReturn(List.of());
        when(historyRepo.lastHistoryTimes(List.of(10))).thenReturn(List.of());

        var result = service.list("MESSAGES", "", "Hỗ trợ");

        assertEquals(1, result.size());
        assertEquals("Hỗ trợ", result.get(0).subject());
        assertTrue(result.get(0).deletable());
    }

    @Test
    void testDetail_forOwner_returnsRequestDetailAndPermissions() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setDescription("Nội dung");
        request.setStatus(RequestStatus.PENDING);
        request.setCreatedAt(LocalDateTime.now().minusDays(1));
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.findById(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());
        when(messageRepo.lastMessageTimes(List.of(5))).thenReturn(List.of());
        when(historyRepo.lastHistoryTimes(List.of(10))).thenReturn(List.of());

        RequestDetail detail = service.detail(10);

        assertEquals("OWNER", detail.access());
        assertTrue(detail.permissions().canDelete());
    }

    @Test
    void testThread_forOwner_mapsMessages() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        Message message = new Message();
        message.setMessId(20);
        message.setConversation(conversation);
        message.setSender(student);
        message.setContent("Xin chào");
        message.setSendAt(LocalDateTime.now());
        when(requestRepo.findById(10)).thenReturn(Optional.of(request));
        when(messageRepo.findThread(5)).thenReturn(List.of(message));

        var result = service.thread(10);

        assertEquals(1, result.size());
        assertEquals("Xin chào", result.get(0).content());
    }

    @Test
    void testAccept_whenPendingStaffAccepts_updatesStatusAndHistory() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nhân viên CNTT");
        staff.setDepartment(department);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));

        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setStatus(RequestStatus.PENDING);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now());
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());
        when(staffRepo.findByDepartment_DepartmentId("CNTT")).thenReturn(List.of(staff));

        RequestDetail detail = service.accept(10);

        assertEquals(RequestStatus.ACCEPTED, request.getStatus());
        assertEquals("DEPT", detail.access());
        verify(historyRepo).save(argThat(h -> "Tiếp nhận yêu cầu".equals(h.getAction())));
    }

    @Test
    void testReject_whenNoPreviousDepartment_rejectsRequest() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nhân viên CNTT");
        staff.setDepartment(department);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));

        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setStatus(RequestStatus.PENDING);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now());
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(forwardingLogRepo.findByRequest_RequestIdOrderByForwardAtDescForwardIdDesc(10)).thenReturn(List.of());

        var result = service.reject(10, "Không thuộc thẩm quyền");

        assertNotNull(result);
        assertEquals(RequestStatus.REJECTED, request.getStatus());
        verify(historyRepo).save(argThat(h -> "Từ chối tiếp nhận".equals(h.getAction())
                && "Không thuộc thẩm quyền".equals(h.getNote())));
    }

    @Test
    void testForward_toOtherDepartment_updatesStatusAndCreatesLog() {
        Department oldDepartment = new Department();
        oldDepartment.setDepartmentId("CNTT");
        oldDepartment.setName("Công nghệ thông tin");
        Department target = new Department();
        target.setDepartmentId("KTX");
        target.setName("Ký túc xá");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nhân viên CNTT");
        staff.setDepartment(oldDepartment);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));

        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(oldDepartment);
        request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now());
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(departmentRepo.findById("KTX")).thenReturn(Optional.of(target));
        when(invitationRepo.findByRequest_RequestIdAndDepartment_DepartmentId(10, "KTX")).thenReturn(Optional.empty());
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());

        RequestDetail detail = service.forward(10, new ForwardBody("KTX", "Chuyển xử lý"));

        assertEquals(RequestStatus.PENDING, request.getStatus());
        assertEquals("KTX", request.getToDepartment().getDepartmentId());
        assertEquals("PENDING", detail.status());
        verify(forwardingLogRepo).save(any(ForwardingLog.class));
    }

    @Test
    void testInvite_validDepartment_savesInvitationAndHistory() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Department invited = new Department();
        invited.setDepartmentId("KTX");
        invited.setName("Ký túc xá");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nhân viên CNTT");
        staff.setDepartment(department);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));

        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now());
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(departmentRepo.findById("KTX")).thenReturn(Optional.of(invited));
        when(invitationRepo.existsByRequest_RequestIdAndDepartment_DepartmentId(10, "KTX")).thenReturn(false);
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());

        RequestDetail detail = service.invite(10, new InviteBody(List.of("KTX"), "Hỗ trợ giám sát"));

        assertEquals("DEPT", detail.access());
        verify(invitationRepo).save(argThat(si -> "KTX".equals(si.getDepartment().getDepartmentId())));
        verify(historyRepo).save(argThat(h -> "Mời đơn vị hỗ trợ".equals(h.getAction())));
    }

    @Test
    void testClose_acceptedRequest_marksConversationClosed() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        department.setName("Công nghệ thông tin");
        Staff staff = new Staff();
        staff.setUserId("staff1");
        staff.setFullName("Nhân viên CNTT");
        staff.setDepartment(department);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));

        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setSubject("Hỗ trợ");
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now());
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());

        RequestDetail detail = service.close(10, "Đã hoàn tất");

        assertEquals(RequestStatus.CLOSED, request.getStatus());
        assertTrue(conversation.isClosed());
        assertEquals("CLOSED", detail.status());
        verify(historyRepo).save(argThat(h -> "Đóng trao đổi".equals(h.getAction())));
    }

    @Test
    void testRecall_withRecentOwnedMessage_marksRecalledAndDeletesAttachments() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        Message message = new Message();
        message.setMessId(20);
        message.setConversation(conversation);
        message.setSender(student);
        message.setType(MessageType.USER);
        message.setSendAt(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusSeconds(1));
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(messageRepo.findById(20)).thenReturn(Optional.of(message));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());

        service.recall(10, 20);

        assertTrue(message.isRecalled());
        assertNull(message.getContent());
        verify(publisher).publish(anyCollection(), argThat(e -> "MESSAGE_RECALLED".equals(e.type())));
    }

    @Test
    void testSend_tooManyFiles_throwsBadRequestWithoutUploadOrSave() {
        Department department = new Department();
        department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation();
        conversation.setConId(5);
        Request request = new Request();
        request.setRequestId(10);
        request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student);
        request.setToDepartment(department);
        request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        List<MultipartFile> files = java.util.stream.IntStream.range(0, 6)
                .mapToObj(i -> mock(MultipartFile.class)).toList();
        files.forEach(f -> when(f.isEmpty()).thenReturn(false));

        ChatException ex = assertThrows(ChatException.class,
                () -> service.send(10, "Tin nhắn", files));

        assertEquals("Mỗi tin nhắn chỉ đính kèm tối đa 5 tệp", ex.getMessage());
        verify(messageRepo, never()).save(any(Message.class));
        verify(cloudinaryService, never()).uploadChat(any());
    }

    @Test
    void testSend_whenRequestDoesNotExist_throwsNotFound() {
        when(requestRepo.findByIdForUpdate(99)).thenReturn(Optional.empty());

        ChatException ex = assertThrows(ChatException.class, () -> service.send(99, "Xin chào", null));

        assertEquals("Yêu cầu không còn tồn tại", ex.getMessage());
        assertEquals(404, ex.getStatus().value());
    }

    @Test
    void testSend_whenOwnerCanSendInClosedConversation_throwsConflict() {
        Department department = new Department(); department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5); conversation.setClosed(true);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student); request.setToDepartment(department); request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        ChatException ex = assertThrows(ChatException.class, () -> service.send(10, "Xin chào", null));

        assertEquals("Yêu cầu không còn trong trạng thái trao đổi", ex.getMessage());
        assertEquals(409, ex.getStatus().value());
    }

    @Test
    void testSend_whenInvitedPending_attemptBeforeAccept_throwsConflict() {
        Department dept = new Department(); dept.setDepartmentId("CNTT");
        Department invitedDept = new Department(); invitedDept.setDepartmentId("KTX");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student); request.setToDepartment(dept); request.setConversation(conversation);
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên"); staff.setDepartment(invitedDept);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestIdAndDepartment_DepartmentId(10, "KTX"))
                .thenReturn(Optional.of(new SupportInvitation()));

        ChatException ex = assertThrows(ChatException.class, () -> service.send(10, "Xin chào", null));

        assertEquals("Đơn vị bạn cần tiếp nhận lời mời hỗ trợ trước khi nhắn tin", ex.getMessage());
        assertEquals(409, ex.getStatus().value());
    }

    @Test
    void testSend_whenFileUnsupported_throwsBadRequestWithoutSave() {
        Department department = new Department(); department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student); request.setToDepartment(department); request.setConversation(conversation);
        MockMultipartFile file = new MockMultipartFile("file", "malware.exe", "application/octet-stream", new byte[]{1});
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        lenient().when(cloudinaryService.extension("malware.exe")).thenReturn("exe");
        List<MultipartFile> files = List.of(file);

        ChatException ex = assertThrows(ChatException.class, () -> service.send(10, null, files));

        assertEquals("Định dạng tệp không được hỗ trợ", ex.getMessage());
        verify(messageRepo, never()).save(any(Message.class));
    }

    @Test
    void testSend_whenFileTooLarge_throwsBadRequestWithoutSave() {
        Department department = new Department(); department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student); request.setToDepartment(department); request.setConversation(conversation);
        MockMultipartFile file = mock(MockMultipartFile.class);
        when(file.isEmpty()).thenReturn(false); when(file.getOriginalFilename()).thenReturn("large.pdf");
        when(file.getSize()).thenReturn(10L * 1024 * 1024 + 1);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(cloudinaryService.extension("large.pdf")).thenReturn("pdf");
        List<MultipartFile> files = List.of(file);

        ChatException ex = assertThrows(ChatException.class, () -> service.send(10, null, files));

        assertEquals("Tệp vượt quá dung lượng cho phép", ex.getMessage());
        verify(messageRepo, never()).save(any(Message.class));
    }

    @Test
    void testDelete_whenRequestDeletedOrMissing_throwsNotFound() {
        when(requestRepo.findByIdForUpdate(99)).thenReturn(Optional.empty());

        ChatException ex = assertThrows(ChatException.class, () -> service.delete(99));

        assertEquals("Yêu cầu không còn tồn tại", ex.getMessage());
        assertEquals(404, ex.getStatus().value());
    }

    @Test
    void testDelete_whenUserIsNotOwner_throwsForbidden() {
        Department department = new Department(); department.setDepartmentId("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên"); staff.setDepartment(department);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.PENDING);
        request.setStudent(student); request.setToDepartment(department); request.setConversation(conversation);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        ChatException ex = assertThrows(ChatException.class, () -> service.delete(10));

        assertEquals("Chỉ người tạo mới được xóa yêu cầu", ex.getMessage());
        assertEquals(403, ex.getStatus().value());
    }

    @Test
    void testReject_whenReasonIsBlank_throwsBadRequestBeforeLoad() {
        Department department = new Department(); department.setDepartmentId("CNTT"); department.setName("CNTT");
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên"); staff.setDepartment(department);
        when(authUtil.loggedInUser()).thenReturn(staff);
        when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));

        ChatException ex = assertThrows(ChatException.class, () -> service.reject(10, "   "));

        assertEquals("Vui lòng nhập lý do từ chối", ex.getMessage());
        assertEquals(400, ex.getStatus().value());
        verify(requestRepo, never()).findByIdForUpdate(anyInt());
    }

    @Test
    void testReject_whenStatusNotPending_throwsConflict() {
        Department dept = new Department(); dept.setDepartmentId("CNTT"); dept.setName("Công nghệ thông tin");
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên"); staff.setDepartment(dept);
        when(authUtil.loggedInUser()).thenReturn(staff); when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setSubject("Hỗ trợ"); request.setStudent(student); request.setToDepartment(dept); request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        ChatException ex = assertThrows(ChatException.class, () -> service.reject(10, "Không phù hợp"));

        assertEquals("Yêu cầu không còn ở trạng thái chờ tiếp nhận", ex.getMessage());
        assertEquals(409, ex.getStatus().value());
    }

    @Test
    void testReject_whenStudentCallsStaffAction_throwsForbidden() {
        Department dept = new Department(); dept.setDepartmentId("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.PENDING);
        request.setStudent(student); request.setToDepartment(dept); request.setConversation(conversation);

        ChatException ex = assertThrows(ChatException.class, () -> service.reject(10, "Lý do"));

        assertEquals("Chức năng này chỉ dành cho nhân viên", ex.getMessage());
        assertEquals(403, ex.getStatus().value());
    }

    @Test
    void testReject_invitedDepartment_removesInvitationAndPublishesEvent() {
        Department main = new Department(); main.setDepartmentId("CNTT"); main.setName("CNTT");
        Department invited = new Department(); invited.setDepartmentId("KTX"); invited.setName("Ký túc xá");
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên KTX"); staff.setDepartment(invited);
        when(authUtil.loggedInUser()).thenReturn(staff); when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setSubject("Hỗ trợ"); request.setStudent(student); request.setToDepartment(main); request.setConversation(conversation);
        SupportInvitation invitation = new SupportInvitation(); invitation.setRequest(request); invitation.setDepartment(invited);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestIdAndDepartment_DepartmentId(10, "KTX")).thenReturn(Optional.of(invitation));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());

        RequestDetail result = service.reject(10, "Không thể hỗ trợ");

        assertNull(result);
        verify(invitationRepo).delete(invitation);
        verify(historyRepo).save(argThat(h -> "Từ chối lời mời hỗ trợ".equals(h.getAction())));
        verify(publisher).publish(anyCollection(), argThat(e -> "REQUEST_CHANGED".equals(e.type())));
    }

    @Test
    void testAccept_whenStudentCallsStaffAction_throwsForbidden() {
        ChatException ex = assertThrows(ChatException.class, () -> service.accept(10));

        assertEquals("Chức năng này chỉ dành cho nhân viên", ex.getMessage());
        assertEquals(403, ex.getStatus().value());
    }

    @Test
    void testAccept_whenPendingRequestIsNotOwnDepartment_throwsForbidden() {
        Department other = new Department(); other.setDepartmentId("KTX"); other.setName("Ký túc xá");
        Department main = new Department(); main.setDepartmentId("CNTT"); main.setName("CNTT");
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên"); staff.setDepartment(other);
        when(authUtil.loggedInUser()).thenReturn(staff); when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.PENDING);
        request.setSubject("Hỗ trợ"); request.setStudent(student); request.setToDepartment(main); request.setConversation(conversation);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));

        ChatException ex = assertThrows(ChatException.class, () -> service.accept(10));

        assertEquals("Bạn không có quyền truy cập yêu cầu này", ex.getMessage());
        assertEquals(403, ex.getStatus().value());
    }

    @Test
    void testAccept_invitedPending_acceptsInvitationAndJoinsConversation() {
        Department main = new Department(); main.setDepartmentId("CNTT"); main.setName("CNTT");
        Department invited = new Department(); invited.setDepartmentId("KTX"); invited.setName("Ký túc xá");
        Staff staff = new Staff(); staff.setUserId("staff1"); staff.setFullName("Nhân viên KTX"); staff.setDepartment(invited);
        when(authUtil.loggedInUser()).thenReturn(staff); when(staffRepo.findById("staff1")).thenReturn(Optional.of(staff));
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setSubject("Hỗ trợ"); request.setStudent(student); request.setToDepartment(main); request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now());
        SupportInvitation invitation = new SupportInvitation(); invitation.setRequest(request); invitation.setDepartment(invited);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestIdAndDepartment_DepartmentId(10, "KTX")).thenReturn(Optional.of(invitation));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of(invitation));
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());

        RequestDetail result = service.accept(10);

        assertTrue(invitation.isAccepted());
        assertEquals("INVITED", result.access());
        verify(historyRepo).save(argThat(h -> "Tiếp nhận lời mời hỗ trợ".equals(h.getAction())));
    }

    @Test
    void testRecall_safeDeleteExceptionIsIgnoredAndMessageStillRecalled() {
        Department dept = new Department(); dept.setDepartmentId("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setStatus(RequestStatus.ACCEPTED);
        request.setStudent(student); request.setToDepartment(dept); request.setConversation(conversation);
        Message message = new Message(); message.setMessId(20); message.setConversation(conversation); message.setSender(student);
        message.setType(MessageType.USER);
        message.setSendAt(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusSeconds(1));
        FileAttachment attachment = new FileAttachment(); attachment.setFileId("bad-file"); attachment.setFileType("application/pdf");
        message.getAttachments().add(attachment);
        when(requestRepo.findByIdForUpdate(10)).thenReturn(Optional.of(request));
        when(messageRepo.findById(20)).thenReturn(Optional.of(message));
        doThrow(new RuntimeException("Cloud unavailable")).when(cloudinaryService).delete("bad-file", "raw");

        service.recall(10, 20);

        assertTrue(message.isRecalled());
        verify(fileRepo).deleteAll(anyCollection());
        verify(cloudinaryService).delete("bad-file", "raw");
    }

    @Test
    void testDetail_lastActivityUsesLaterMessageOrHistoryTime() {
        Department dept = new Department(); dept.setDepartmentId("CNTT"); dept.setName("CNTT");
        Conversation conversation = new Conversation(); conversation.setConId(5);
        Request request = new Request(); request.setRequestId(10); request.setSubject("Hỗ trợ"); request.setDescription("Nội dung");
        request.setStatus(RequestStatus.PENDING); request.setStudent(student); request.setToDepartment(dept); request.setConversation(conversation);
        request.setCreatedAt(LocalDateTime.now().minusDays(2));
        LocalDateTime messageTime = LocalDateTime.now().minusHours(2);
        LocalDateTime historyTime = LocalDateTime.now().minusHours(1);
        when(requestRepo.findById(10)).thenReturn(Optional.of(request));
        when(invitationRepo.findByRequest_RequestId(10)).thenReturn(List.of());
        when(historyRepo.findByRequest_RequestIdOrderByCreateAtDescHistoryIdDesc(10)).thenReturn(List.of());
        when(messageRepo.lastMessageTimes(List.of(5))).thenReturn(List.<Object[]>of(new Object[]{5, messageTime}));
        when(historyRepo.lastHistoryTimes(List.of(10))).thenReturn(List.<Object[]>of(new Object[]{10, historyTime}));

        RequestDetail result = service.detail(10);

        assertEquals(historyTime, result.updatedAt());
    }
}
