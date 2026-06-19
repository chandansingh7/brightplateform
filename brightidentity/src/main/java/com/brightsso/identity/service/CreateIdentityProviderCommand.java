package com.brightsso.identity.service;

import com.brightsso.identity.domain.IdentityProviderType;

import java.util.UUID;

public record CreateIdentityProviderCommand(
        UUID tenantId,
        String name,
        IdentityProviderType providerType,
        String configJson,
        boolean enabled,
        int displayOrder,
        java.util.Set<String> emailDomains
) {
}
