package nvt.vn.student_web_core.security.services;

import nvt.vn.student_web_core.model.AccountStatus;
import nvt.vn.student_web_core.model.Admin;
import nvt.vn.student_web_core.model.Staff;
import nvt.vn.student_web_core.model.Student;
import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.repository.UserRepo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserDetailsImpl & UserDetailsServiceImpl")
class UserDetailsTest {

    @Mock
    private UserRepo userRepo;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    private static User student(AccountStatus status) {
        Student s = new Student();
        s.setUserId("sv001");
        s.setFullName("Nguyen Van A");
        s.setEmail("a@school.edu.vn");
        s.setPassword("hashed");
        s.setStatus(status);
        return s;
    }

    @Test
    @DisplayName("build() lay du thong tin va quyen ROLE_STUDENT")
    void build_student() {
        UserDetailsImpl d = UserDetailsImpl.build(student(AccountStatus.ACTIVE));
        assertEquals("sv001", d.getUsername());
        assertEquals("Nguyen Van A", d.getFullName());
        assertEquals("a@school.edu.vn", d.getEmail());
        assertEquals("hashed", d.getPassword());
        List<String> roles = d.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        assertEquals(List.of("ROLE_STUDENT"), roles);
    }

    @Test
    @DisplayName("Quyen theo vai tro staff / admin")
    void build_staffAndAdmin() {
        Staff staff = new Staff();
        staff.setUserId("st1");
        staff.setStatus(AccountStatus.ACTIVE);
        Admin admin = new Admin();
        admin.setUserId("ad1");
        admin.setStatus(AccountStatus.ACTIVE);
        assertEquals("ROLE_STAFF", UserDetailsImpl.build(staff).getAuthorities().iterator().next().getAuthority());
        assertEquals("ROLE_ADMIN", UserDetailsImpl.build(admin).getAuthorities().iterator().next().getAuthority());
    }

    @Test
    @DisplayName("Tai khoan ACTIVE: kich hoat; cac co con lai la true")
    void flags_active() {
        UserDetailsImpl d = UserDetailsImpl.build(student(AccountStatus.ACTIVE));
        assertTrue(d.isEnabled());
        assertTrue(d.isAccountNonExpired());
        assertTrue(d.isCredentialsNonExpired());
        assertTrue(d.isAccountNonLocked());
    }

    @Test
    @DisplayName("Tai khoan LOCKED: khong duoc kich hoat")
    void flags_locked() {
        UserDetailsImpl d = UserDetailsImpl.build(student(AccountStatus.LOCKED));
        assertFalse(d.isEnabled());
        assertFalse(d.isAccountNonLocked());
    }

    @Test
    @DisplayName("Constructor truc tiep giu nguyen du lieu")
    void constructor_direct() {
        UserDetailsImpl d = new UserDetailsImpl("u", "Ten", "e@x", "pw",
                List.of(new SimpleGrantedAuthority("ROLE_STAFF")), true);
        assertEquals("u", d.getUsername());
        assertEquals("pw", d.getPassword());
        assertTrue(d.isEnabled());
        d.setFullName("Moi");
        d.setEmail("m@x");
        assertEquals("Moi", d.getFullName());
        assertEquals("m@x", d.getEmail());
    }

    @Test
    @DisplayName("loadUserByUsername tim thay -> tra ve UserDetails")
    void loadUser_found() {
        when(userRepo.findById("sv001")).thenReturn(Optional.of(student(AccountStatus.ACTIVE)));
        UserDetails d = userDetailsService.loadUserByUsername("sv001");
        assertEquals("sv001", d.getUsername());
    }

    @Test
    @DisplayName("loadUserByUsername khong thay -> UsernameNotFoundException")
    void loadUser_notFound() {
        when(userRepo.findById("none")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> userDetailsService.loadUserByUsername("none"));
    }
}
