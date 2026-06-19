package com.brightsso.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record CreateClientRequest(
        @NotNull UUID tenantId,
        @NotBlank String name,
        boolean confidential,
        @NotEmpty Set<@NotBlank String> redirectUris,
        @NotEmpty Set<@NotBlank String> scopes,
        String clientPublicKeyPem
) {
}
