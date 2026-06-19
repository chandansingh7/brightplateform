package com.brightsso.gate.portal;

/**
 * Validates optional post-login redirects from the portal sign-in page.
 */
public final class PortalReturnUrl {

    private PortalReturnUrl() {
    }

    public static String resolve(String returnUrl) {
        if (returnUrl == null || returnUrl.isBlank()) {
            return "/portal";
        }
        if (!returnUrl.startsWith("/") || returnUrl.startsWith("//")) {
            return "/portal";
        }
        if (returnUrl.startsWith("/admin") || returnUrl.startsWith("/portal")) {
            return returnUrl;
        }
        return "/portal";
    }
}
