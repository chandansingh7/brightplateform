package com.brightsso.auth.jwt;

import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public record ParsedToken(
        String subject,
        Optional<UUID> userId,
        Optional<UUID> tenantId,
        Optional<String> email,
        Optional<String> clientId,
        Optional<String> scope,
        Optional<String> grantType,
        Instant issuedAt,
        Instant expiresAt,
        boolean active
) {

    public static ParsedToken fromJwt(Jwt jwt) {
        Instant issuedAt = jwt.getIssuedAt();
        Instant expiresAt = jwt.getExpiresAt();
        boolean active = expiresAt != null && expiresAt.isAfter(Instant.now());

        String subject = jwt.getSubject();
        Optional<String> grantType = Optional.ofNullable(jwt.getClaimAsString("grant_type"));
        Optional<String> clientIdClaim = Optional.ofNullable(jwt.getClaimAsString("client_id"));
        Optional<String> email = Optional.ofNullable(jwt.getClaimAsString(JwtService.EMAIL_CLAIM));
        Optional<UUID> tenantId = Optional.ofNullable(jwt.getClaimAsString(JwtService.TENANT_ID_CLAIM))
                .flatMap(ParsedToken::parseUuid);

        Optional<UUID> userId;
        Optional<String> clientId;
        if (grantType.filter("client_credentials"::equals).isPresent()) {
            userId = Optional.empty();
            clientId = clientIdClaim.or(() -> Optional.ofNullable(subject));
        } else {
            userId = parseUuid(subject);
            clientId = clientIdClaim;
        }

        Optional<String> scope = Optional.ofNullable(jwt.getClaimAsString("scope"));

        return new ParsedToken(
                subject,
                userId,
                tenantId,
                email,
                clientId,
                scope,
                grantType,
                issuedAt != null ? issuedAt : Instant.EPOCH,
                expiresAt != null ? expiresAt : Instant.EPOCH,
                active
        );
    }

    public static ParsedToken inactive() {
        return new ParsedToken(
                null,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Instant.EPOCH,
                Instant.EPOCH,
                false
        );
    }

    private static Optional<UUID> parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
