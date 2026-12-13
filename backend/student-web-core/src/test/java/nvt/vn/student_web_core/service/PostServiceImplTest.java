package nvt.vn.student_web_core.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import nvt.vn.student_web_core.model.Comment;
import nvt.vn.student_web_core.model.FileAttachment;
import nvt.vn.student_web_core.model.ForumPost;
import nvt.vn.student_web_core.model.NotificationType;
import nvt.vn.student_web_core.model.SavedPost;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.model.ViewStatus;
import nvt.vn.student_web_core.model.Vote;
import nvt.vn.student_web_core.model.VoteType;
import nvt.vn.student_web_core.payload.CommentDTO;
import nvt.vn.student_web_core.payload.CommentRequest;
import nvt.vn.student_web_core.payload.PostDTO;
import nvt.vn.student_web_core.payload.PostResponse;
import nvt.vn.student_web_core.repository.CommentRepo;
import nvt.vn.student_web_core.repository.ForumPostRepo;
import nvt.vn.student_web_core.repository.SavedPostRepo;
import nvt.vn.student_web_core.repository.UserRepo;
import nvt.vn.student_web_core.repository.VoteRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("PostServiceImpl - dien dan: bai viet, cam xuc, binh luan, luu bai")
class PostServiceImplTest {

    private static final long MB = 1024L * 1024L;

    @Mock
    private ForumPostRepo forumPostRepo;
    @Mock
    private UserRepo userRepo;
    @Mock
    private VoteRepo voteRepo;
    @Mock
    private SavedPostRepo savedPostRepo;
    @Mock
    private CommentRepo commentRepo;
    @Mock
    private CloudinaryService cloudinaryService;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PostServiceImpl service;

    private Student author;
    private Student me;

    @BeforeEach
    void setUp() {
        author = student("author", "Tac Gia");
        me = student("me", "Toi");
        when(userRepo.findById("author")).thenReturn(Optional.of(author));
        when(userRepo.findById("me")).thenReturn(Optional.of(me));
        when(forumPostRepo.save(any(ForumPost.class))).thenAnswer(inv -> inv.getArgument(0));
        when(commentRepo.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cloudinaryService.extension(any())).thenAnswer(inv -> {
            String n = inv.getArgument(0);
            return n == null || !n.contains(".") ? "" : n.substring(n.lastIndexOf('.') + 1).toLowerCase();
        });
    }


    private static Student student(String id, String name) {
        Student s = new Student();
        s.setUserId(id);
        s.setFullName(name);
        return s;
    }

    private ForumPost visiblePost(int id) {
        ForumPost p = new ForumPost();
        p.setPostId(id);
        p.setTitle("Tieu de " + id);
        p.setContent("Noi dung " + id);
        p.setStatus(ViewStatus.VISIBLE);
        p.setAuthor(author);
        p.setCreateAt(LocalDateTime.of(2026, 1, 1, 8, 0));
        when(forumPostRepo.findById(id)).thenReturn(Optional.of(p));
        return p;
    }

    private static MultipartFile file(String name, String type, long size) {
        MultipartFile f = mock(MultipartFile.class);
        when(f.getOriginalFilename()).thenReturn(name);
        when(f.getContentType()).thenReturn(type);
        when(f.getSize()).thenReturn(size);
        when(f.isEmpty()).thenReturn(size == 0);
        return f;
    }

    private static Comment comment(int id, User user, ForumPost post, Comment parent, LocalDateTime at, boolean active) {
        Comment c = new Comment();
        c.setCommentId(id);
        c.setContent("BL " + id);
        c.setUser(user);
        c.setForumPost(post);
        c.setParentComment(parent);
        c.setCreateAt(at);
        c.setActive(active);
        return c;
    }

    private static ResponseStatusException status(Runnable r) {
        return assertThrows(ResponseStatusException.class, r::run);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void runSpec(Specification<ForumPost> spec, CriteriaBuilder cb) {
        Root root = mock(Root.class);
        CriteriaQuery query = mock(CriteriaQuery.class);
        spec.toPredicate(root, query, cb);
    }

    @Nested
    @DisplayName("getAllPost / getHiddenPosts / getPostById")
    class Listing {

        @SuppressWarnings("unchecked")
        private Page<ForumPost> stubPage(ForumPost... posts) {
            Page<ForumPost> page = new PageImpl<>(List.of(posts), PageRequest.of(0, 10), posts.length);
            when(forumPostRepo.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
            return page;
        }

        @Test
        @DisplayName("Lay bang tin khong tu khoa: map sang DTO + thong tin phan trang")
        void getAllPost_basic() {
            ForumPost p = visiblePost(1);
            stubPage(p);

            PostResponse r = service.getAllPost(null, 0, 10, "desc", "me");

            assertEquals(1, r.getContent().size());
            PostDTO dto = r.getContent().get(0);
            assertEquals(1, dto.getPostId());
            assertEquals("author", dto.getAuthorId());
            assertEquals("Tac Gia", dto.getAuthorName());
            assertEquals("student", dto.getAuthorRole());
            assertEquals(0, r.getPageNumber());
            assertEquals(10, r.getPageSize());
            assertEquals(1L, r.getTotalElements());
            assertEquals(1, r.getTotalPages());
            assertTrue(r.isLastPage());
        }

        @Test
        @DisplayName("Sap xep desc/asc va tu khoa duoc dua vao Pageable/Specification")
        void getAllPost_sortAndKeyword() {
            stubPage();
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);

            service.getAllPost("  Java ", 1, 5, "asc", "me");

            verify(forumPostRepo).findAll(spec.capture(), pageable.capture());
            assertEquals(1, pageable.getValue().getPageNumber());
            assertEquals(5, pageable.getValue().getPageSize());
            assertTrue(pageable.getValue().getSort().getOrderFor("createAt").isAscending());

            CriteriaBuilder cb = mock(CriteriaBuilder.class);
            runSpec(spec.getValue(), cb);
            verify(cb).equal(any(), eq(ViewStatus.VISIBLE));
            verify(cb).like(any(), eq("%java%"));
        }

        @Test
        @DisplayName("Mac dinh sap xep moi nhat truoc; tu khoa trang bi bo qua")
        void getAllPost_defaultSortAndBlankKeyword() {
            stubPage();
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
            ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);

            service.getAllPost("   ", 0, 10, "desc", "me");

            verify(forumPostRepo).findAll(spec.capture(), pageable.capture());
            assertTrue(pageable.getValue().getSort().getOrderFor("createAt").isDescending());
            CriteriaBuilder cb = mock(CriteriaBuilder.class);
            runSpec(spec.getValue(), cb);
            verify(cb, never()).like(any(), anyString());
        }

        @Test
        @DisplayName("Bai viet da an: loc theo HIDDEN va co tu khoa")
        void getHiddenPosts() {
            ForumPost p = visiblePost(2);
            p.setStatus(ViewStatus.HIDDEN);
            stubPage(p);
            ArgumentCaptor<Specification> spec = ArgumentCaptor.forClass(Specification.class);

            PostResponse r = service.getHiddenPosts("abc", 0, 10, "asc", "ad");

            assertEquals(1, r.getContent().size());
            assertEquals(ViewStatus.HIDDEN, r.getContent().get(0).getStatus());
            verify(forumPostRepo).findAll(spec.capture(), any(Pageable.class));
            CriteriaBuilder cb = mock(CriteriaBuilder.class);
            runSpec(spec.getValue(), cb);
            verify(cb).equal(any(), eq(ViewStatus.HIDDEN));
            verify(cb).like(any(), eq("%abc%"));
        }

        @Test
        @DisplayName("Bai viet da an: khong tu khoa, sap xep giam dan")
        void getHiddenPosts_noKeyword() {
            stubPage();
            PostResponse r = service.getHiddenPosts(null, 0, 10, "desc", "ad");
            assertTrue(r.getContent().isEmpty());
        }

        @Test
        @DisplayName("getPostById: bai hien thi -> DTO day du cam xuc/dem binh luan/da luu")
        void getPostById_ok() {
            ForumPost p = visiblePost(3);
            Vote v = new Vote();
            v.setUser(me);
            v.setVoteType(VoteType.LOVE);
            p.getVotes().add(v);
            FileAttachment f = new FileAttachment();
            f.setFileId("f1");
            f.setFileName("a.pdf");
            f.setFileUrl("http://x/a.pdf");
            f.setFileType("application/pdf");
            f.setFileSize(1234);
            p.getAttachments().add(f);
            when(commentRepo.countByForumPostAndIsActiveTrue(p)).thenReturn(7L);
            when(savedPostRepo.existsByUser_UserIdAndForumPost_PostId("me", 3)).thenReturn(true);

            PostDTO dto = service.getPostById(3, "me");

            assertEquals(1L, dto.getReactionCount());
            assertEquals(VoteType.LOVE, dto.getMyReaction());
            assertEquals("LOVE", dto.getReactionSummary().get(0).getReactionType());
            assertEquals("me", dto.getReactionSummary().get(0).getUserId());
            assertEquals(7L, dto.getCommentCount());
            assertTrue(dto.isSaved());
            assertEquals(1, dto.getAttachments().size());
            assertEquals("a.pdf", dto.getAttachments().get(0).getFileName());
            assertEquals(1234, dto.getAttachments().get(0).getFileSize());
            assertEquals(3, dto.getAttachments().get(0).getForumPostId());
        }

        @Test
        @DisplayName("getPostById: nguoi khac xem -> myReaction null")
        void getPostById_otherViewer() {
            ForumPost p = visiblePost(3);
            Vote v = new Vote();
            v.setUser(me);
            v.setVoteType(VoteType.LIKE);
            p.getVotes().add(v);
            assertNull(service.getPostById(3, "author").getMyReaction());
        }

        @Test
        @DisplayName("Bai khong ton tai hoac da an -> 404")
        void getPostById_notFound() {
            when(forumPostRepo.findById(99)).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.getPostById(99, "me")).getStatusCode().value());

            ForumPost hidden = visiblePost(5);
            hidden.setStatus(ViewStatus.HIDDEN);
            assertEquals(404, status(() -> service.getPostById(5, "me")).getStatusCode().value());
        }

        @Test
        @DisplayName("Bai viet khong co tac gia/dinh kem/cam xuc (null) van map duoc")
        void toDto_nullSafe() {
            ForumPost p = visiblePost(6);
            p.setAuthor(null);
            p.setAttachments(null);
            p.setVotes(null);
            PostDTO dto = service.getPostById(6, "me");
            assertNull(dto.getAuthorId());
            assertTrue(dto.getAttachments().isEmpty());
            assertTrue(dto.getReactionSummary().isEmpty());
            assertNull(dto.getMyReaction());
        }
    }

    @Nested
    @DisplayName("createPost / createPostWithFiles")
    class Create {

        @Test
        @DisplayName("Tao bai khong tep: luu bai HIEN THI, tac gia dung, tieu de/noi dung duoc trim")
        void createPost_ok() {
            PostDTO req = new PostDTO();
            req.setTitle("  Tieu de  ");
            req.setContent("  Noi dung ");

            PostDTO dto = service.createPost(req, "me");

            ArgumentCaptor<ForumPost> captor = ArgumentCaptor.forClass(ForumPost.class);
            verify(forumPostRepo).save(captor.capture());
            ForumPost saved = captor.getValue();
            assertEquals("Tieu de", saved.getTitle());
            assertEquals("Noi dung", saved.getContent());
            assertEquals(ViewStatus.VISIBLE, saved.getStatus());
            assertSame(me, saved.getAuthor());
            assertEquals("Tieu de", dto.getTitle());
            assertEquals("me", dto.getAuthorId());
        }

        @Test
        @DisplayName("Thieu tieu de / noi dung -> 400")
        void create_missingFields() {
            assertEquals(400, status(() -> service.createPostWithFiles(null, "c", null, "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("  ", "c", null, "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("t", null, null, "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("t", "   ", null, "me")).getStatusCode().value());
            verify(forumPostRepo, never()).save(any());
        }

        @Test
        @DisplayName("Tieu de > 200 ky tu hoac noi dung > 5000 ky tu -> 400; dung bang gioi han -> OK")
        void create_lengthLimits() {
            assertEquals(400, status(() -> service.createPostWithFiles("a".repeat(201), "c", null, "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c".repeat(5001), null, "me")).getStatusCode().value());
            PostDTO ok = service.createPostWithFiles("a".repeat(200), "c".repeat(5000), null, "me");
            assertEquals(200, ok.getTitle().length());
        }

        @Test
        @DisplayName("Nguoi dung khong ton tai -> 404")
        void create_userNotFound() {
            when(userRepo.findById("ghost")).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.createPostWithFiles("t", "c", null, "ghost")).getStatusCode().value());
        }

        @Test
        @DisplayName("Qua 5 tep dinh kem -> 400; tep rong bi bo qua khi dem")
        void create_tooManyFiles() {
            List<MultipartFile> six = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                six.add(file("a" + i + ".png", "image/png", 10));
            }
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c", six, "me")).getStatusCode().value());

            List<MultipartFile> fiveAndEmpty = new ArrayList<>(six.subList(0, 5));
            fiveAndEmpty.add(file("empty.png", "image/png", 0));
            fiveAndEmpty.add(null);
            when(cloudinaryService.uploadForum(any())).thenReturn(new CloudinaryService.UploadedFile("p", "http://u", "image", "png", 10));
            assertEquals(5, service.createPostWithFiles("t", "c", fiveAndEmpty, "me").getAttachments().size());
        }

        @Test
        @DisplayName("Dinh dang khong ho tro / khong co duoi -> 400")
        void create_unsupportedExtension() {
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c", List.of(file("virus.exe", "app/x", 10)), "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c", List.of(file("noext", "app/x", 10)), "me")).getStatusCode().value());
        }

        @Test
        @DisplayName("Anh/tai lieu > 10MB, video > 50MB -> 400")
        void create_fileTooLarge() {
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c", List.of(file("a.png", "image/png", 10 * MB + 1)), "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c", List.of(file("a.pdf", "application/pdf", 10 * MB + 1)), "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createPostWithFiles("t", "c", List.of(file("a.mp4", "video/mp4", 50 * MB + 1)), "me")).getStatusCode().value());
        }

        @Test
        @DisplayName("Tong dung luong > 100MB -> 400")
        void create_totalTooLarge() {
            List<MultipartFile> files = List.of(
                    file("a.mp4", "video/mp4", 40 * MB),
                    file("b.mp4", "video/mp4", 40 * MB),
                    file("c.mp4", "video/mp4", 40 * MB));
            ResponseStatusException ex = status(() -> service.createPostWithFiles("t", "c", files, "me"));
            assertEquals(400, ex.getStatusCode().value());
            assertTrue(ex.getReason().contains("100MB"));
        }

        @Test
        @DisplayName("Dang bai co tep: upload len Cloudinary va gan dinh kem vao bai")
        void create_withFiles() {
            when(cloudinaryService.uploadForum(any())).thenReturn(
                    new CloudinaryService.UploadedFile("pid", "http://cdn/a.png", "image", "png", 2048));

            PostDTO dto = service.createPostWithFiles("t", "c", List.of(file("a.png", "image/png", 2048)), "me");

            assertEquals(1, dto.getAttachments().size());
            assertEquals("a.png", dto.getAttachments().get(0).getFileName());
            assertEquals("http://cdn/a.png", dto.getAttachments().get(0).getFileUrl());
            assertEquals("image/png", dto.getAttachments().get(0).getFileType());
            assertEquals(2048, dto.getAttachments().get(0).getFileSize());
        }

        @Test
        @DisplayName("Thieu content-type -> suy ra tu ket qua upload")
        void create_contentTypeFallback() {
            when(cloudinaryService.uploadForum(any())).thenReturn(
                    new CloudinaryService.UploadedFile("pid", "http://cdn/a.pdf", "raw", "pdf", 10));
            PostDTO dto = service.createPostWithFiles("t", "c", List.of(file("a.pdf", null, 10)), "me");
            assertEquals("raw/pdf", dto.getAttachments().get(0).getFileType());
        }

        @Test
        @DisplayName("Luu bai that bai -> don dep tep da upload (loi xoa bi bo qua) roi nem lai loi")
        void create_saveFails_cleansUploads() {
            when(cloudinaryService.uploadForum(any())).thenReturn(
                    new CloudinaryService.UploadedFile("pid", "http://cdn/a.png", "image", "png", 10));
            when(forumPostRepo.save(any(ForumPost.class))).thenThrow(new IllegalStateException("db down"));
            org.mockito.Mockito.doThrow(new RuntimeException("cloud down"))
                    .when(cloudinaryService).delete("pid", "image");

            assertThrows(IllegalStateException.class,
                    () -> service.createPostWithFiles("t", "c", List.of(file("a.png", "image/png", 10)), "me"));

            verify(cloudinaryService).delete("pid", "image");
        }
    }

    @Nested
    @DisplayName("reactToPost / deleteReactionOfPost")
    class Reactions {

        @Test
        @DisplayName("Tha cam xuc lan dau: tao Vote moi")
        void react_new() {
            ForumPost p = visiblePost(1);

            PostDTO dto = service.reactToPost(1, "love", "me");

            assertEquals(1, p.getVotes().size());
            assertEquals(VoteType.LOVE, p.getVotes().get(0).getVoteType());
            assertSame(me, p.getVotes().get(0).getUser());
            assertEquals(VoteType.LOVE, dto.getMyReaction());
            verify(forumPostRepo).save(p);
        }

        @Test
        @DisplayName("Doi cam xuc: cap nhat Vote cu, khong them Vote moi")
        void react_change() {
            ForumPost p = visiblePost(1);
            Vote old = new Vote();
            old.setUser(me);
            old.setVoteType(VoteType.LIKE);
            p.getVotes().add(old);

            service.reactToPost(1, "LOVE", "me");

            assertEquals(1, p.getVotes().size());
            assertEquals(VoteType.LOVE, old.getVoteType());
        }

        @Test
        @DisplayName("Loai cam xuc sai hoac null -> 400")
        void react_invalidType() {
            visiblePost(1);
            assertEquals(400, status(() -> service.reactToPost(1, "HATE", "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.reactToPost(1, null, "me")).getStatusCode().value());
        }

        @Test
        @DisplayName("Bai khong ton tai / nguoi dung khong ton tai -> 404")
        void react_notFound() {
            when(forumPostRepo.findById(9)).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.reactToPost(9, "LIKE", "me")).getStatusCode().value());
            visiblePost(1);
            when(userRepo.findById("ghost")).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.reactToPost(1, "LIKE", "ghost")).getStatusCode().value());
        }

        @Test
        @DisplayName("Bo cam xuc: xoa Vote khoi bai va repo")
        void deleteReaction_existing() {
            ForumPost p = visiblePost(1);
            Vote v = new Vote();
            v.setUser(me);
            v.setVoteType(VoteType.WOW);
            p.getVotes().add(v);

            PostDTO dto = service.deleteReactionOfPost(1, "me");

            assertTrue(p.getVotes().isEmpty());
            assertNull(dto.getMyReaction());
            verify(voteRepo).delete(v);
            verify(forumPostRepo).save(p);
        }

        @Test
        @DisplayName("Bo cam xuc khi chua tha: khong lam gi")
        void deleteReaction_none() {
            visiblePost(1);
            service.deleteReactionOfPost(1, "me");
            verify(voteRepo, never()).delete(any());
            verify(forumPostRepo, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getAllCommentByPostId / createComment")
    class Comments {

        @Test
        @DisplayName("Khong co binh luan -> danh sach rong")
        void list_empty() {
            ForumPost p = visiblePost(1);
            when(commentRepo.findByForumPostAndIsActiveTrue(p)).thenReturn(List.of());
            assertTrue(service.getAllCommentByPostId(1, false).isEmpty());
            when(commentRepo.findByForumPostAndIsActiveTrue(p)).thenReturn(null);
            assertTrue(service.getAllCommentByPostId(1, false).isEmpty());
        }

        @Test
        @DisplayName("Gom phan hoi (ke ca tra loi long nhau) vao binh luan goc, sap xep cu -> moi")
        void list_buildsTree() {
            ForumPost p = visiblePost(1);
            LocalDateTime t = LocalDateTime.of(2026, 1, 1, 10, 0);
            Comment root1 = comment(1, author, p, null, t, true);
            Comment reply1 = comment(2, me, p, root1, t.plusMinutes(5), true);
            Comment nested = comment(3, author, p, reply1, t.plusMinutes(10), true);
            Comment root2 = comment(4, me, p, null, t.plusMinutes(1), true);
            when(commentRepo.findByForumPostAndIsActiveTrue(p)).thenReturn(List.of(nested, root2, reply1, root1));

            List<CommentDTO> tree = service.getAllCommentByPostId(1, false);

            assertEquals(2, tree.size());
            assertEquals(1, tree.get(0).getCommentId());
            assertEquals(4, tree.get(1).getCommentId());
            assertEquals(List.of(2, 3), tree.get(0).getReplies().stream().map(CommentDTO::getCommentId).toList());
            assertTrue(tree.get(1).getReplies().isEmpty());
            assertEquals("author", tree.get(0).getAuthorId());
            assertEquals("student", tree.get(0).getAuthorRole());
        }

        @Test
        @DisplayName("Binh luan khong co thoi gian duoc xep cuoi, khong co user van map duoc")
        void list_nullTimeAndUser() {
            ForumPost p = visiblePost(1);
            Comment a = comment(1, null, p, null, null, true);
            Comment b = comment(2, me, p, null, LocalDateTime.of(2026, 1, 1, 0, 0), true);
            when(commentRepo.findByForumPostAndIsActiveTrue(p)).thenReturn(List.of(a, b));

            List<CommentDTO> tree = service.getAllCommentByPostId(1, false);

            assertEquals(List.of(2, 1), tree.stream().map(CommentDTO::getCommentId).toList());
            assertNull(tree.get(1).getAuthorId());
        }

        @Test
        @DisplayName("Quan tri vien: xem ca bai da an va binh luan bi an")
        void list_admin() {
            ForumPost p = visiblePost(1);
            p.setStatus(ViewStatus.HIDDEN);
            Comment hidden = comment(1, me, p, null, LocalDateTime.now(), false);
            when(commentRepo.findByForumPost(p)).thenReturn(List.of(hidden));

            List<CommentDTO> tree = service.getAllCommentByPostId(1, true);

            assertEquals(1, tree.size());
            assertFalse(tree.get(0).isActive());
            verify(commentRepo, never()).findByForumPostAndIsActiveTrue(any());
        }

        @Test
        @DisplayName("Quan tri vien xem bai khong ton tai -> 404; nguoi thuong xem bai bi an -> 404")
        void list_notFound() {
            when(forumPostRepo.findById(9)).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.getAllCommentByPostId(9, true)).getStatusCode().value());
            ForumPost p = visiblePost(1);
            p.setStatus(ViewStatus.HIDDEN);
            assertEquals(404, status(() -> service.getAllCommentByPostId(1, false)).getStatusCode().value());
        }

        @Test
        @DisplayName("Binh luan goc: luu, thong bao cho tac gia bai viet")
        void create_root() {
            ForumPost p = visiblePost(1);
            CommentRequest req = new CommentRequest();
            req.setContent("  Hay qua  ");

            CommentDTO dto = service.createComment(1, req, "me");

            ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
            verify(commentRepo).save(captor.capture());
            Comment saved = captor.getValue();
            assertEquals("Hay qua", saved.getContent());
            assertTrue(saved.isActive());
            assertSame(p, saved.getForumPost());
            assertSame(me, saved.getUser());
            assertNull(saved.getParentComment());
            assertEquals("Hay qua", dto.getContent());
            verify(notificationService).send(eq("author"), eq(NotificationType.NEW_COMMENT), anyString());
            verify(notificationService, never()).send(anyString(), eq(NotificationType.NEW_COMMENT_REPLY), anyString());
        }

        @Test
        @DisplayName("Tra loi: gan vao binh luan GOC, thong bao cho chu binh luan va tac gia bai viet")
        void create_replyToReply_attachesToRoot() {
            ForumPost p = visiblePost(1);
            Student commenter = student("commenter", "Nguoi BL");
            Comment root = comment(10, commenter, p, null, LocalDateTime.now(), true);
            Comment child = comment(11, author, p, root, LocalDateTime.now(), true);
            when(commentRepo.findById(11)).thenReturn(Optional.of(child));
            CommentRequest req = new CommentRequest();
            req.setContent("tra loi");
            req.setParentId(11);

            service.createComment(1, req, "me");

            ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
            verify(commentRepo).save(captor.capture());
            assertSame(root, captor.getValue().getParentComment());
            verify(notificationService).send(eq("commenter"), eq(NotificationType.NEW_COMMENT_REPLY), anyString());
            verify(notificationService).send(eq("author"), eq(NotificationType.NEW_COMMENT), anyString());
        }

        @Test
        @DisplayName("Noi dung rong / null / request null -> 400")
        void create_blank() {
            visiblePost(1);
            CommentRequest blank = new CommentRequest();
            blank.setContent("   ");
            assertEquals(400, status(() -> service.createComment(1, blank, "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createComment(1, new CommentRequest(), "me")).getStatusCode().value());
            assertEquals(400, status(() -> service.createComment(1, null, "me")).getStatusCode().value());
            verify(commentRepo, never()).save(any());
        }

        @Test
        @DisplayName("Noi dung > 1000 ky tu -> 400; dung 1000 -> OK")
        void create_tooLong() {
            visiblePost(1);
            CommentRequest tooLong = new CommentRequest();
            tooLong.setContent("a".repeat(1001));
            assertEquals(400, status(() -> service.createComment(1, tooLong, "me")).getStatusCode().value());
            CommentRequest ok = new CommentRequest();
            ok.setContent("a".repeat(1000));
            assertEquals(1000, service.createComment(1, ok, "me").getContent().length());
        }

        @Test
        @DisplayName("Binh luan cha khong ton tai -> 404; thuoc bai khac / khong gan bai -> 400")
        void create_parentProblems() {
            visiblePost(1);
            CommentRequest req = new CommentRequest();
            req.setContent("x");
            req.setParentId(50);

            when(commentRepo.findById(50)).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.createComment(1, req, "me")).getStatusCode().value());

            ForumPost other = new ForumPost();
            other.setPostId(2);
            when(commentRepo.findById(50)).thenReturn(Optional.of(comment(50, author, other, null, null, true)));
            assertEquals(400, status(() -> service.createComment(1, req, "me")).getStatusCode().value());

            when(commentRepo.findById(50)).thenReturn(Optional.of(comment(50, author, null, null, null, true)));
            assertEquals(400, status(() -> service.createComment(1, req, "me")).getStatusCode().value());
        }

        @Test
        @DisplayName("Bai / nguoi dung khong ton tai -> 404")
        void create_notFound() {
            CommentRequest req = new CommentRequest();
            req.setContent("x");
            when(forumPostRepo.findById(9)).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.createComment(9, req, "me")).getStatusCode().value());
            visiblePost(1);
            when(userRepo.findById("ghost")).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.createComment(1, req, "ghost")).getStatusCode().value());
        }
    }

    @Nested
    @DisplayName("savePost / unsavePost / getSavedPosts")
    class Saved {

        @Test
        @DisplayName("Luu bai lan dau: tao SavedPost")
        void save_new() {
            ForumPost p = visiblePost(1);
            when(savedPostRepo.existsByUser_UserIdAndForumPost_PostId("me", 1)).thenReturn(false);

            service.savePost(1, "me");

            ArgumentCaptor<SavedPost> captor = ArgumentCaptor.forClass(SavedPost.class);
            verify(savedPostRepo).save(captor.capture());
            assertSame(p, captor.getValue().getForumPost());
            assertSame(me, captor.getValue().getUser());
            assertEquals(1, p.getSavedPosts().size());
        }

        @Test
        @DisplayName("Luu bai da luu: khong tao ban ghi trung")
        void save_duplicate() {
            visiblePost(1);
            when(savedPostRepo.existsByUser_UserIdAndForumPost_PostId("me", 1)).thenReturn(true);
            PostDTO dto = service.savePost(1, "me");
            verify(savedPostRepo, never()).save(any());
            assertTrue(dto.isSaved());
        }

        @Test
        @DisplayName("Luu bai: bai / nguoi dung khong ton tai -> 404")
        void save_notFound() {
            when(forumPostRepo.findById(9)).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.savePost(9, "me")).getStatusCode().value());
            visiblePost(1);
            when(userRepo.findById("ghost")).thenReturn(Optional.empty());
            assertEquals(404, status(() -> service.savePost(1, "ghost")).getStatusCode().value());
        }

        @Test
        @DisplayName("Bo luu: xoa SavedPost")
        void unsave_existing() {
            ForumPost p = visiblePost(1);
            SavedPost sp = new SavedPost();
            sp.setUser(me);
            sp.setForumPost(p);
            p.getSavedPosts().add(sp);
            when(savedPostRepo.findByUser_UserIdAndForumPost_PostId("me", 1)).thenReturn(sp);

            service.unsavePost(1, "me");

            assertTrue(p.getSavedPosts().isEmpty());
            verify(savedPostRepo).delete(sp);
            verify(forumPostRepo).save(p);
        }

        @Test
        @DisplayName("Bo luu bai chua luu: khong lam gi")
        void unsave_none() {
            visiblePost(1);
            when(savedPostRepo.findByUser_UserIdAndForumPost_PostId("me", 1)).thenReturn(null);
            service.unsavePost(1, "me");
            verify(savedPostRepo, never()).delete(any());
        }

        @Test
        @DisplayName("Danh sach da luu: chi gom bai dang HIEN THI")
        void getSaved_filtersHidden() {
            ForumPost visible = visiblePost(1);
            ForumPost hidden = visiblePost(2);
            hidden.setStatus(ViewStatus.HIDDEN);
            SavedPost s1 = new SavedPost();
            s1.setForumPost(visible);
            SavedPost s2 = new SavedPost();
            s2.setForumPost(hidden);
            SavedPost s3 = new SavedPost();
            Page<SavedPost> page = new PageImpl<>(List.of(s1, s2, s3), PageRequest.of(0, 10), 3);
            when(savedPostRepo.findByUser_UserId(eq("me"), any(Pageable.class))).thenReturn(page);

            PostResponse r = service.getSavedPosts("me", 0, 10);

            assertEquals(1, r.getContent().size());
            assertEquals(1, r.getContent().get(0).getPostId());
            assertEquals(3L, r.getTotalElements());
            assertTrue(r.isLastPage());
        }
    }
}
