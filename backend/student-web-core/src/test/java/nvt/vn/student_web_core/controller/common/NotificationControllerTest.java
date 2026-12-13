package nvt.vn.student_web_core.controller.common;

import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.payload.NotificationDTO;
import nvt.vn.student_web_core.payload.NotificationResponse;
import nvt.vn.student_web_core.payload.UnreadCountResponse;
import nvt.vn.student_web_core.service.NotificationService;
import nvt.vn.student_web_core.util.AuthUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("NotificationController - thong bao ca nhan cua nguoi dang dang nhap")
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;
    @Mock
    private AuthUtil authUtil;

    @InjectMocks
    private NotificationController controller;

    @BeforeEach
    void setUp() {
        Student me = new Student();
        me.setUserId("sv001");
        when(authUtil.loggedInUser()).thenReturn(me);
    }

    @Test
    @DisplayName("GET /notifications: chi lay thong bao cua chinh nguoi dang nhap")
    void list() {
        NotificationResponse page = new NotificationResponse();
        when(notificationService.getAllNotification("hoc", 1, 5, "sv001")).thenReturn(page);

        ResponseEntity<NotificationResponse> res = controller.getNotifications("hoc", 1, 5);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(page, res.getBody());
    }

    @Test
    @DisplayName("PUT /notifications/{id}/read")
    void markAsRead() {
        NotificationDTO dto = new NotificationDTO(3, "x", null, true, null);
        when(notificationService.markToReaded(3, "sv001")).thenReturn(dto);

        ResponseEntity<NotificationDTO> res = controller.markAsRead(3);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(dto, res.getBody());
    }

    @Test
    @DisplayName("GET /notifications/unread-count")
    void unread() {
        UnreadCountResponse count = new UnreadCountResponse();
        count.setUnreadCount(5);
        when(notificationService.getUnreadCount("sv001")).thenReturn(count);

        ResponseEntity<UnreadCountResponse> res = controller.getUnread();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(5L, res.getBody().getUnreadCount());
    }
}
