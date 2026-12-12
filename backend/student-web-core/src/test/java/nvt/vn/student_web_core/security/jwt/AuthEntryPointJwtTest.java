package nvt.vn.student_web_core.security.jwt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AuthEntryPointJwt - tra 401 dang JSON")
class AuthEntryPointJwtTest {

    @Test
    @DisplayName("commence() tra ve 401, JSON gom status/error/message/path")
    void commence_writesJson401() throws Exception {
        AuthEntryPointJwt entryPoint = new AuthEntryPointJwt();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/forum/posts");
        request.setServletPath("/api/forum/posts");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new BadCredentialsException("Full authentication is required"));

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        String body = response.getContentAsString();
        assertTrue(body.contains("\"error\":\"Unauthorized\""), body);
        assertTrue(body.contains("\"status\":401"), body);
        assertTrue(body.contains("Full authentication is required"), body);
        assertTrue(body.contains("/api/forum/posts"), body);
    }

    @Test
    @DisplayName("Ngoai le khac loai van tra ve 401")
    void commence_otherException() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new AuthEntryPointJwt().commence(new MockHttpServletRequest(), response,
                new InsufficientAuthenticationException("thieu quyen"));
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("thieu quyen"));
    }
}
