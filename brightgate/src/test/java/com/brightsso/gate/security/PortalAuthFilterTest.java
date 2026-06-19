package com.brightsso.gate.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalAuthFilterTest {

    private final PortalAuthFilter filter = new PortalAuthFilter(null, null);

    @Test
    void shouldNotFilterStaticAssets() {
        assertTrue(filter.shouldNotFilter(request("/css/portal.css")));
        assertTrue(filter.shouldNotFilter(request("/js/portal.js")));
    }

    @Test
    void shouldFilterProtectedPortalRoutes() {
        assertFalse(filter.shouldNotFilter(request("/portal")));
        assertFalse(filter.shouldNotFilter(request("/portal/applications")));
    }

    @Test
    void shouldFilterProtectedAdminRoutes() {
        assertFalse(filter.shouldNotFilter(request("/admin")));
        assertFalse(filter.shouldNotFilter(request("/admin/")));
    }

    @Test
    void shouldNotFilterUnrelatedPaths() {
        assertTrue(filter.shouldNotFilter(request("/health")));
        assertTrue(filter.shouldNotFilter(request("/oauth2/token")));
    }

    private static MockHttpServletRequest request(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(uri);
        return request;
    }
}
