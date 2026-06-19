package com.brightsso.gate.security;

import com.brightsso.gate.config.GateProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InternalApiAuthFilterTest {

    @Test
    void allowsInternalRequestWithMatchingApiKey() throws Exception {
        GateProperties properties = new GateProperties();
        properties.setAdminApiKey("secret-key");
        InternalApiAuthFilter filter = new InternalApiAuthFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/audit/export");
        request.addHeader("X-Admin-Api-Key", "secret-key");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
    }

    @Test
    void rejectsInternalRequestWithoutApiKeyWhenConfigured() throws Exception {
        GateProperties properties = new GateProperties();
        properties.setAdminApiKey("secret-key");
        InternalApiAuthFilter filter = new InternalApiAuthFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/audit/export");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
    }

    @Test
    void skipsNonInternalPaths() throws Exception {
        GateProperties properties = new GateProperties();
        properties.setAdminApiKey("secret-key");
        InternalApiAuthFilter filter = new InternalApiAuthFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
    }
}
