package com.brightsso.identity.service;

import java.util.Set;
import java.util.UUID;

public record RegisterClientCommand(
        UUID tenantId,
        String name,
        boolean confidential,
        Set<String> redirectUris,
        Set<String> scopes,
        String clientPublicKeyPem
) {
}
