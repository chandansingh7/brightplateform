package com.brightsso.auth.jwt;

import java.time.Instant;
import java.util.UUID;

public record AccessTokenClaims(
        UUID userId,
        String email,
        UUID tenantId,
        Instant issuedAt,
        Instant expiresAt
) {
}
