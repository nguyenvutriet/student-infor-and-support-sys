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

import java.util.List;
import java.util.Optional;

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
}
