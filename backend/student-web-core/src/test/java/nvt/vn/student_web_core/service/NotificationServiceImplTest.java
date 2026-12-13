package nvt.vn.student_web_core.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import nvt.vn.student_web_core.model.Notification;
import nvt.vn.student_web_core.model.NotificationType;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.payload.NotificationDTO;
import nvt.vn.student_web_core.payload.NotificationResponse;
import nvt.vn.student_web_core.payload.UnreadCountResponse;
import nvt.vn.student_web_core.repository.NotificationRepo;
import nvt.vn.student_web_core.repository.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("NotificationServiceImpl - thong bao ca nhan")
class NotificationServiceImplTest {

    @Mock
    private NotificationRepo notificationRepo;
    @Mock
    private UserRepo userRepo;

    @InjectMocks
    private NotificationServiceImpl service;

    private Student user;
    private final List<Notification> saved = new ArrayList<>();

    @BeforeEach
    void setUp() {
        user = new Student();
        user.setUserId("sv001");
        when(userRepo.findById("sv001")).thenReturn(Optional.of(user));
        when(notificationRepo.save(any(Notification.class))).thenAnswer(inv -> {
            saved.add(inv.getArgument(0));
            return inv.getArgument(0);
        });
        when(notificationRepo.saveAll(any())).thenAnswer(inv -> {
            for (Object o : (Iterable<?>) inv.getArgument(0)) {
                saved.add((Notification) o);
            }
            return List.of();
        });
    }

    private static Notification noti(int id, String content, boolean read) {
        Notification n = new Notification();
        n.setNotiId(id);
        n.setContent(content);
        n.setRead(read);
        n.setType(NotificationType.NEW_COMMENT);
        n.setCreateAt(LocalDateTime.of(2026, 1, 1, 8, 0));
        return n;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void runSpec(Specification<Notification> spec, CriteriaBuilder cb) {
        Root root = mock(Root.class);
        Path userPath = mock(Path.class);
        when(root.get("user")).thenReturn(userPath);
        CriteriaQuery query = mock(CriteriaQuery.class);
        spec.toPredicate(root, query, cb);
    }

    /* ---------------- xem danh sach ---------------- */

    @Test
    @DisplayName("Xem thong bao: map sang DTO, sap xep moi nhat truoc, co thong tin phan trang")
    void getAll_mapsAndPages() {
        Page<Notification> page = new PageImpl<>(List.of(noti(1, "Noi dung 1", false), noti(2, "Noi dung 2", true)),
                PageRequest.of(0, 10), 2);
        when(notificationRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);

        NotificationResponse res = service.getAllNotification(null, 0, 10, "sv001");

        verify(notificationRepo).findAll(any(Specification.class), pageable.capture());
        assertTrue(pageable.getValue().getSort().getOrderFor("createAt").isDescending());
        assertEquals(2, res.getContent().size());
        NotificationDTO first = res.getContent().get(0);
        assertEquals(1, first.getNotiId());
        assertEquals("Noi dung 1", first.getContent());
        assertEquals(NotificationType.NEW_COMMENT, first.getType());
        assertFalse(first.isRead());
        assertTrue(res.getContent().get(1).isRead());
        assertEquals(0, res.getPageNumber());
        assertEquals(10, res.getPageSize());
        assertEquals(2L, res.getTotalElements());
        assertEquals(1, res.getTotalPages());
        assertTrue(res.isLastPage());
    }

    @Test
    @DisplayName("Dieu kien loc luon theo nguoi dung hien tai; co tu khoa thi them LIKE chu thuong")
    void getAll_specification() {
        when(notificationRepo.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.<Notification>of(), PageRequest.of(0, 5), 0));
        ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);

        service.getAllNotification("  Hoc PHI ", 0, 5, "sv001");

        verify(notificationRepo).findAll(spec.capture(), any(Pageable.class));
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        runSpec(spec.getValue(), cb);
        verify(cb).equal(any(), eq("sv001"));
        verify(cb).like(any(), eq("%hoc phi%"));
    }

    @Test
    @DisplayName("Tu khoa rong / null khong them dieu kien LIKE")
    void getAll_blankKeyword() {
        when(notificationRepo.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.<Notification>of(), PageRequest.of(0, 5), 0));
        ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);

        service.getAllNotification("   ", 0, 5, "sv001");

        verify(notificationRepo).findAll(spec.capture(), any(Pageable.class));
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        runSpec(spec.getValue(), cb);
        verify(cb, never()).like(any(), anyString());
    }

    @Test
    @DisplayName("Khong co thong bao nao -> danh sach rong")
    void getAll_empty() {
        when(notificationRepo.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.<Notification>of(), PageRequest.of(0, 10), 0));
        NotificationResponse res = service.getAllNotification(null, 0, 10, "sv001");
        assertTrue(res.getContent().isEmpty());
        assertEquals(0L, res.getTotalElements());
    }

    /* ---------------- danh dau da doc / dem chua doc ---------------- */

    @Test
    @DisplayName("Danh dau da doc: doi trang thai, luu va tra ve DTO")
    void markAsRead() {
        Notification n = noti(7, "x", false);
        when(notificationRepo.findByNotiIdAndUser_UserId(7, "sv001")).thenReturn(n);

        NotificationDTO dto = service.markToReaded(7, "sv001");

        assertTrue(n.isRead());
        verify(notificationRepo).save(n);
        assertEquals(7, dto.getNotiId());
        assertTrue(dto.isRead());
    }

    @Test
    @DisplayName("Danh dau thong bao khong ton tai / cua nguoi khac -> 404")
    void markAsRead_notFound() {
        when(notificationRepo.findByNotiIdAndUser_UserId(9, "sv001")).thenReturn(null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.markToReaded(9, "sv001"));
        assertEquals(404, ex.getStatusCode().value());
        verify(notificationRepo, never()).save(any());
    }

    @Test
    @DisplayName("Dem thong bao chua doc")
    void unreadCount() {
        when(notificationRepo.countByUser_UserIdAndIsReadFalse("sv001")).thenReturn(4L);
        UnreadCountResponse res = service.getUnreadCount("sv001");
        assertEquals(4L, res.getUnreadCount());
    }

    /* ---------------- gui thong bao ---------------- */

    @Test
    @DisplayName("send: tao thong bao chua doc, gan nguoi nhan, loai va thoi gian")
    void send_creates() {
        service.send("sv001", NotificationType.NEW_COMMENT, "Co binh luan moi");

        assertEquals(1, saved.size());
        Notification n = saved.get(0);
        assertSame(user, n.getUser());
        assertEquals("Co binh luan moi", n.getContent());
        assertEquals(NotificationType.NEW_COMMENT, n.getType());
        assertFalse(n.isRead());
        assertNotNull(n.getCreateAt());
    }

    @Test
    @DisplayName("send: tham so thieu/rong -> bo qua im lang")
    void send_ignoresInvalidInput() {
        service.send(null, NotificationType.NEW_COMMENT, "x");
        service.send("sv001", null, "x");
        service.send("sv001", NotificationType.NEW_COMMENT, null);
        service.send("sv001", NotificationType.NEW_COMMENT, "   ");
        verify(notificationRepo, never()).save(any());
        verify(userRepo, never()).findById(anyString());
    }

    @Test
    @DisplayName("send: nguoi nhan khong ton tai -> UsernameNotFoundException")
    void send_unknownUser() {
        when(userRepo.findById("ghost")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> service.send("ghost", NotificationType.NEW_COMMENT, "x"));
    }

    @Test
    @DisplayName("send: noi dung > 1000 ky tu bi cat con 1000")
    void send_truncates() {
        service.send("sv001", NotificationType.NEW_COMMENT, "a".repeat(1500));
        assertEquals(1000, saved.get(0).getContent().length());

        saved.clear();
        service.send("sv001", NotificationType.NEW_COMMENT, "b".repeat(1000));
        assertEquals(1000, saved.get(0).getContent().length());
    }

    @Test
    @DisplayName("sendToMany: tao mot thong bao cho moi nguoi nhan hop le, cat noi dung dai")
    void sendToMany() {
        User u2 = new Student();
        u2.setUserId("sv002");
        when(userRepo.findAllById(any())).thenReturn(List.of(user, u2));

        service.sendToMany(List.of("sv001", "sv002", "khong-co"), NotificationType.NEW_COMMENT, "c".repeat(1200));

        assertEquals(2, saved.size());
        assertEquals(1000, saved.get(0).getContent().length());
        assertEquals("sv002", saved.get(1).getUser().getUserId());
        assertFalse(saved.get(0).isRead());
    }

    @Test
    @DisplayName("sendToMany: danh sach rong/null, thieu loai/noi dung, khong tim thay ai -> khong luu")
    void sendToMany_ignoresInvalidInput() {
        service.sendToMany(null, NotificationType.NEW_COMMENT, "x");
        service.sendToMany(List.of(), NotificationType.NEW_COMMENT, "x");
        service.sendToMany(List.of("sv001"), null, "x");
        service.sendToMany(List.of("sv001"), NotificationType.NEW_COMMENT, null);
        service.sendToMany(List.of("sv001"), NotificationType.NEW_COMMENT, " ");
        when(userRepo.findAllById(any())).thenReturn(List.of());
        service.sendToMany(List.of("ghost"), NotificationType.NEW_COMMENT, "x");
        verify(notificationRepo, never()).saveAll(any());
    }

    @Test
    @DisplayName("sendToAll: chia lo 1000 nguoi, 2500 nguoi -> 3 lan luu, tong 2500 thong bao")
    void sendToAll_batches() {
        List<User> everyone = new ArrayList<>();
        for (int i = 0; i < 2500; i++) {
            Student s = new Student();
            s.setUserId("u" + i);
            everyone.add(s);
        }
        when(userRepo.findAll()).thenReturn(everyone);
        when(userRepo.findAllById(any())).thenAnswer(inv -> {
            List<User> found = new ArrayList<>();
            for (Object id : (Iterable<?>) inv.getArgument(0)) {
                Student s = new Student();
                s.setUserId((String) id);
                found.add(s);
            }
            return found;
        });

        service.sendToAll(NotificationType.NEW_COMMENT, "Thong bao chung");

        verify(notificationRepo, times(3)).saveAll(any());
        assertEquals(2500, saved.size());
    }

    @Test
    @DisplayName("sendToAll: thieu loai/noi dung hoac khong co nguoi dung -> khong lam gi")
    void sendToAll_ignoresInvalidInput() {
        service.sendToAll(null, "x");
        service.sendToAll(NotificationType.NEW_COMMENT, null);
        service.sendToAll(NotificationType.NEW_COMMENT, "  ");
        when(userRepo.findAll()).thenReturn(List.of());
        service.sendToAll(NotificationType.NEW_COMMENT, "x");
        verify(notificationRepo, never()).saveAll(any());
    }
}
