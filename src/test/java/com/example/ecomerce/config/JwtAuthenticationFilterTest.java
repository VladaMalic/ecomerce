package com.example.ecomerce.config;

import com.example.ecomerce.model.User;
import com.example.ecomerce.repository.UserRepository;
import com.example.ecomerce.service.JwtService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "a-test-secret-that-is-at-least-32-bytes-long";
    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, 60_000));
    private final JwtAuthenticationFilter filter =
            new JwtAuthenticationFilter(jwtService, userRepository);

    @BeforeEach
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validBearerTokenAuthenticatesTheDatabaseUser() throws Exception {
        User user = user("alice", "USER");
        when(userRepository.findUserByUsername("alice")).thenReturn(user);
        MockHttpServletRequest request = requestWithToken(jwtService.generateToken(user));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();
        FilterChain chain = (servletRequest, servletResponse) -> {
            continued.set(true);
            assertEquals("alice", SecurityContextHolder.getContext().getAuthentication().getName());
        };

        filter.doFilter(request, response, chain);

        assertTrue(continued.get());
        assertEquals(200, response.getStatus());
    }

    @Test
    void invalidBearerTokenReturns401WithoutContinuing() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(requestWithToken("invalid"), response,
                (request, result) -> continued.set(true));

        assertEquals(401, response.getStatus());
        assertEquals("{\"error\":\"Unauthorized\"}", response.getContentAsString());
        assertFalse(continued.get());
    }

    @Test
    void validTokenForUnknownUserReturns401() throws Exception {
        User user = user("missing", "USER");
        when(userRepository.findUserByUsername("missing")).thenReturn(null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(requestWithToken(jwtService.generateToken(user)), response,
                (request, result) -> continued.set(true));

        assertEquals(401, response.getStatus());
        assertFalse(continued.get());
    }

    @Test
    void requestWithoutBearerTokenContinuesAnonymously() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            continued.set(true);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        });

        assertTrue(continued.get());
        assertEquals(200, response.getStatus());
    }

    private MockHttpServletRequest requestWithToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private User user(String username, String role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setRole(role);
        return user;
    }
}
