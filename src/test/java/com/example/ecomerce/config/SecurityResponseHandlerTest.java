package com.example.ecomerce.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityResponseHandlerTest {

    @Test
    void accessDeniedReturnsJson403() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JsonAccessDeniedHandler().handle(
                new MockHttpServletRequest(),
                response,
                new AccessDeniedException("Forbidden"));

        assertEquals(403, response.getStatus());
        assertEquals("application/json", response.getContentType());
        assertEquals("{\"error\":\"Forbidden\"}", response.getContentAsString());
    }

    @Test
    void unauthenticatedRequestReturnsJson401() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JsonAuthenticationEntryPoint().commence(
                new MockHttpServletRequest(),
                response,
                new InsufficientAuthenticationException("Unauthorized"));

        assertEquals(401, response.getStatus());
        assertEquals("application/json", response.getContentType());
        assertEquals("{\"error\":\"Unauthorized\"}", response.getContentAsString());
    }
}
