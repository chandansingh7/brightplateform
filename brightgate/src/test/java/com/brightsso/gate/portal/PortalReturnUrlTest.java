package com.brightsso.gate.portal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PortalReturnUrlTest {

    @Test
    void defaultsToPortalWhenMissing() {
        assertEquals("/portal", PortalReturnUrl.resolve(null));
        assertEquals("/portal", PortalReturnUrl.resolve(""));
        assertEquals("/portal", PortalReturnUrl.resolve("   "));
    }

    @Test
    void allowsAdminAndPortalPaths() {
        assertEquals("/admin", PortalReturnUrl.resolve("/admin"));
        assertEquals("/admin/links", PortalReturnUrl.resolve("/admin/links"));
        assertEquals("/portal/applications", PortalReturnUrl.resolve("/portal/applications"));
    }

    @Test
    void rejectsOpenRedirects() {
        assertEquals("/portal", PortalReturnUrl.resolve("//evil.example"));
        assertEquals("/portal", PortalReturnUrl.resolve("https://evil.example"));
        assertEquals("/portal", PortalReturnUrl.resolve("/health"));
    }
}
