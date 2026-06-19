package com.brightsso.identity.api.dto;

import com.brightsso.identity.domain.ClientApplication;

import java.util.Set;
import java.util.UUID;

public record ClientResponse(
        UUID id,
        UUID tenantId,
        String clientId,
        String name,
        Set<String> redirectUris,
        Set<String> scopes,
        boolean confidential,
        boolean enabled,
        boolean pkceRequired,
        boolean publicKeyConfigured,
        String plainTextSecret
) {

    public static ClientResponse from(ClientApplication client) {
        return from(client, null);
    }

    public static ClientResponse from(ClientApplication client, String plainTextSecret) {
        UUID tenantId = client.getTenant() != null ? client.getTenant().getId() : null;
        return new ClientResponse(
                client.getId(),
                tenantId,
                client.getClientId(),
                client.getName(),
                Set.copyOf(client.getRedirectUris()),
                Set.copyOf(client.getScopes()),
                client.isConfidential(),
                client.isEnabled(),
                client.isPkceRequired(),
                client.isPublicKeyConfigured(),
                plainTextSecret
        );
    }
}
