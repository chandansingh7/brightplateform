package com.brightsso.identity.service;

public record UpdateIdentityProviderCommand(
        String name,
        String configJson,
        boolean enabled,
        int displayOrder,
        java.util.Set<String> emailDomains
) {
}
