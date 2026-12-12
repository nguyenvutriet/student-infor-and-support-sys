package nvt.vn.student_web_core.util;

import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.repository.UserRepo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthUtil - lay nguoi dung dang dang nhap")
class AuthUtilTest {

    @Mock
    private UserRepo userRepo;
    @InjectMocks
    private AuthUtil authUtil;

    @BeforeEach
    void login() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("sv001", null, List.of()));
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("loggedInUser tra ve user theo ten dang nhap trong SecurityContext")
    void loggedInUser_found() {
        Student s = new Student();
        s.setUserId("sv001");
        s.setEmail("a@x.vn");
        when(userRepo.findById("sv001")).thenReturn(Optional.of(s));

        assertSame(s, authUtil.loggedInUser());
        assertEquals("a@x.vn", authUtil.loggedInEmail());
    }

    @Test
    @DisplayName("Khong tim thay user -> RuntimeException")
    void loggedInUser_notFound() {
        when(userRepo.findById("sv001")).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> authUtil.loggedInUser());
        assertThrows(RuntimeException.class, () -> authUtil.loggedInEmail());
    }
}
