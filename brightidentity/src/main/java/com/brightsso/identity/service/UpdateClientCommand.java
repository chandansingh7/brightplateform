package com.brightsso.identity.service;

import java.util.Set;

public record UpdateClientCommand(
        String name,
        Set<String> redirectUris,
        Set<String> scopes,
        boolean enabled,
        String clientPublicKeyPem,
        boolean clearPublicKey
) {
}
