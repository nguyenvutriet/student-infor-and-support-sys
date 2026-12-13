package nvt.vn.student_web_core.controller.common;

import nvt.vn.student_web_core.model.Admin;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.payload.CommentDTO;
import nvt.vn.student_web_core.payload.CommentRequest;
import nvt.vn.student_web_core.payload.PostDTO;
import nvt.vn.student_web_core.payload.PostResponse;
import nvt.vn.student_web_core.payload.ReportRequest;
import nvt.vn.student_web_core.payload.ReportResponse;
import nvt.vn.student_web_core.service.PostService;
import nvt.vn.student_web_core.service.ReportService;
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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ForumController - uy quyen cho PostService/ReportService")
class ForumControllerTest {

    @Mock
    private PostService postService;
    @Mock
    private AuthUtil authUtil;
    @Mock
    private ReportService reportService;

    @InjectMocks
    private ForumController controller;

    private final PostDTO postDto = new PostDTO();

    @BeforeEach
    void setUp() {
        Student me = new Student();
        me.setUserId("sv001");
        when(authUtil.loggedInUser()).thenReturn(me);
    }

    @Test
    @DisplayName("GET /posts")
    void getPosts() {
        PostResponse page = new PostResponse();
        when(postService.getAllPost("abc", 0, 10, "desc", "sv001")).thenReturn(page);

        ResponseEntity<PostResponse> res = controller.getPosts("abc", 0, 10, "desc");

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(page, res.getBody());
    }

    @Test
    @DisplayName("GET /posts/{id}")
    void getPost() {
        when(postService.getPostById(5, "sv001")).thenReturn(postDto);
        ResponseEntity<PostDTO> res = controller.getPost(5);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(postDto, res.getBody());
    }

    @Test
    @DisplayName("POST /posts (JSON) -> 201")
    void createPost() {
        PostDTO req = new PostDTO();
        when(postService.createPost(req, "sv001")).thenReturn(postDto);
        ResponseEntity<PostDTO> res = controller.createPost(req);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertSame(postDto, res.getBody());
    }

    @Test
    @DisplayName("POST /posts (multipart) -> 201")
    void createPostWithFiles() {
        List<MultipartFile> files = List.of(mock(MultipartFile.class));
        when(postService.createPostWithFiles("t", "c", files, "sv001")).thenReturn(postDto);
        ResponseEntity<PostDTO> res = controller.createPostWithFiles("t", "c", files);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertSame(postDto, res.getBody());
    }

    @Test
    @DisplayName("PUT / DELETE /posts/{id}/reaction")
    void reactions() {
        when(postService.reactToPost(1, "LIKE", "sv001")).thenReturn(postDto);
        when(postService.deleteReactionOfPost(1, "sv001")).thenReturn(postDto);
        assertEquals(HttpStatus.OK, controller.reactPost(1, "LIKE").getStatusCode());
        assertSame(postDto, controller.delPostReaction(1).getBody());
        verify(postService).deleteReactionOfPost(1, "sv001");
    }

    @Test
    @DisplayName("GET /posts/{id}/comments: sinh vien khong phai admin")
    void comments_nonAdmin() {
        List<CommentDTO> list = List.of(new CommentDTO());
        when(postService.getAllCommentByPostId(1, false)).thenReturn(list);
        ResponseEntity<List<CommentDTO>> res = controller.getPostComments(1);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(list, res.getBody());
    }

    @Test
    @DisplayName("GET /posts/{id}/comments: admin duoc xem ca binh luan bi an")
    void comments_admin() {
        Admin admin = new Admin();
        admin.setUserId("ad001");
        when(authUtil.loggedInUser()).thenReturn(admin);
        List<CommentDTO> list = List.of();
        when(postService.getAllCommentByPostId(1, true)).thenReturn(list);
        assertSame(list, controller.getPostComments(1).getBody());
    }

    @Test
    @DisplayName("POST /posts/{id}/comments -> 201")
    void createComment() {
        CommentRequest req = new CommentRequest();
        CommentDTO dto = new CommentDTO();
        when(postService.createComment(1, req, "sv001")).thenReturn(dto);
        ResponseEntity<CommentDTO> res = controller.createComment(1, req);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertSame(dto, res.getBody());
    }

    @Test
    @DisplayName("Luu / bo luu / danh sach da luu")
    void saved() {
        PostResponse page = new PostResponse();
        when(postService.savePost(1, "sv001")).thenReturn(postDto);
        when(postService.unsavePost(1, "sv001")).thenReturn(postDto);
        when(postService.getSavedPosts("sv001", 0, 10)).thenReturn(page);

        assertSame(postDto, controller.savePost(1).getBody());
        assertSame(postDto, controller.unsavePost(1).getBody());
        assertSame(page, controller.getSavedPosts(0, 10).getBody());
    }

    @Test
    @DisplayName("POST /reports -> 201")
    void report() {
        ReportRequest req = new ReportRequest();
        ReportResponse out = new ReportResponse();
        when(reportService.reportPostOrComment(req, "sv001")).thenReturn(out);
        ResponseEntity<ReportResponse> res = controller.reportPostorComment(req);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertSame(out, res.getBody());
    }
}
