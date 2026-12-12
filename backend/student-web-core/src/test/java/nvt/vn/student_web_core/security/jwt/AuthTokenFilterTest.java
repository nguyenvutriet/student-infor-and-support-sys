package nvt.vn.student_web_core.security.jwt;

import jakarta.servlet.http.HttpServletResponse;
import nvt.vn.student_web_core.security.services.UserDetailsImpl;
import nvt.vn.student_web_core.security.services.UserDetailsServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AuthTokenFilter - xac thuc JWT tu cookie")
class AuthTokenFilterTest {

    @Mock
    private JwtUtils jwtUtils;
    @Mock
    private UserDetailsServiceImpl userDetailsService;

    private AuthTokenFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new AuthTokenFilter();
        ReflectionTestUtils.setField(filter, "jwtUtils", jwtUtils);
        ReflectionTestUtils.setField(filter, "userDetailsService", userDetailsService);
        request = new MockHttpServletRequest("GET", "/api/forum/posts");
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static UserDetailsImpl user(boolean active) {
        return new UserDetailsImpl("sv001", "A", "a@x", "pw",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")), active);
    }

    @Test
    @DisplayName("Khong co cookie -> request di tiep, khong xac thuc")
    void noToken_continuesAnonymously() throws Exception {
        when(jwtUtils.getJwtFromCookies(request)).thenReturn(null);

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtils, never()).validateJwtToken(anyString());
    }

    @Test
    @DisplayName("Token khong hop le -> khong xac thuc nhung van cho di tiep")
    void invalidToken_noAuthentication() throws Exception {
        when(jwtUtils.getJwtFromCookies(request)).thenReturn("bad");
        when(jwtUtils.validateJwtToken("bad")).thenReturn(false);

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(userDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    @DisplayName("Token hop le -> dat Authentication vao SecurityContext")
    void validToken_setsAuthentication() throws Exception {
        when(jwtUtils.getJwtFromCookies(request)).thenReturn("good");
        when(jwtUtils.validateJwtToken("good")).thenReturn(true);
        when(jwtUtils.getUserNameFromJwtToken("good")).thenReturn("sv001");
        when(userDetailsService.loadUserByUsername("sv001")).thenReturn(user(true));

        filter.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("sv001", ((UserDetailsImpl) auth.getPrincipal()).getUsername());
        assertTrue(auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_STUDENT")));
        assertNotNull(auth.getDetails());
        assertNotNull(chain.getRequest());
    }

    @Test
    @DisplayName("Tai khoan bi khoa -> 401 va dung chuoi filter")
    void lockedAccount_returns401() throws Exception {
        when(jwtUtils.getJwtFromCookies(request)).thenReturn("good");
        when(jwtUtils.validateJwtToken("good")).thenReturn(true);
        when(jwtUtils.getUserNameFromJwtToken("good")).thenReturn("sv001");
        when(userDetailsService.loadUserByUsername("sv001")).thenReturn(user(false));

        filter.doFilter(request, response, chain);

        assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        assertNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("Loi khi nap user -> bi nuot, request van di tiep va khong xac thuc")
    void loadUserThrows_continuesAnonymously() throws Exception {
        when(jwtUtils.getJwtFromCookies(request)).thenReturn("good");
        when(jwtUtils.validateJwtToken("good")).thenReturn(true);
        when(jwtUtils.getUserNameFromJwtToken("good")).thenReturn("ghost");
        when(userDetailsService.loadUserByUsername("ghost"))
                .thenThrow(new org.springframework.security.core.userdetails.UsernameNotFoundException("x"));

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
