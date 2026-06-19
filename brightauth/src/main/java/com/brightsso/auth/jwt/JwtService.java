package com.brightsso.auth.jwt;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.config.JwtSigningAlgorithm;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.User;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class JwtService {

    static final String EMAIL_CLAIM = "email";
    static final String TENANT_ID_CLAIM = "tenant_id";
    static final String NAME_CLAIM = "name";
    static final String ROLES_CLAIM = "roles";
    static final String GROUPS_CLAIM = "groups";
    static final String CLIENT_ID_CLAIM = "client_id";
    static final String GRANT_TYPE_CLAIM = "grant_type";
    static final String SCOPE_CLAIM = "scope";

    private final AuthProperties properties;
    private final JwtSigningKeyService signingKeyService;
    private final TokenIntrospectionService tokenIntrospectionService;

    public JwtService(
            AuthProperties properties,
            JwtSigningKeyService signingKeyService,
            TokenIntrospectionService tokenIntrospectionService
    ) {
        this.properties = properties;
        this.signingKeyService = signingKeyService;
        this.tokenIntrospectionService = tokenIntrospectionService;
    }

    public String issueAccessToken(User user) {
        return issueAccessToken(user, Set.of("openid", "profile", "email"));
    }

    public String issueAccessToken(User user, Set<String> scopes) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.getAccessTokenTtl());
        Set<String> normalizedScopes = normalizeScopes(scopes);

        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .issuer(properties.getIssuer().toString())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(SCOPE_CLAIM, String.join(" ", normalizedScopes))
                .claim(TENANT_ID_CLAIM, user.getTenant().getId().toString())
                .claim(ROLES_CLAIM, roleNames(user))
                .claim(GROUPS_CLAIM, groupNames(user));

        if (normalizedScopes.contains("email")) {
            builder.claim(EMAIL_CLAIM, user.getEmail());
        }
        if (normalizedScopes.contains("profile")) {
            builder.claim(NAME_CLAIM, user.getDisplayName());
        }

        return encode(builder.build());
    }

    public String issueClientAccessToken(ClientApplication client, Set<String> scopes) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.getAccessTokenTtl());
        String scopeValue = scopes.stream().sorted().collect(Collectors.joining(" "));
        UUID tenantId = client.getTenant() != null ? client.getTenant().getId() : null;

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(properties.getIssuer().toString())
                .subject(client.getClientId())
                .audience(List.of(client.getClientId()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(CLIENT_ID_CLAIM, client.getClientId())
                .claim(GRANT_TYPE_CLAIM, "client_credentials")
                .claim(SCOPE_CLAIM, scopeValue);

        if (tenantId != null) {
            claims.claim(TENANT_ID_CLAIM, tenantId.toString());
        }

        return encode(claims.build());
    }

    private static List<String> roleNames(User user) {
        return user.getRoles().stream()
                .map(role -> role.getName())
                .sorted()
                .collect(Collectors.toList());
    }

    private static List<String> groupNames(User user) {
        return user.getGroups().stream()
                .map(group -> group.getName())
                .sorted()
                .collect(Collectors.toList());
    }

    public String issueIdToken(User user, String clientId) {
        return issueIdToken(user, clientId, Set.of("openid", "profile", "email"));
    }

    public String issueIdToken(User user, String clientId, Set<String> scopes) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.getAccessTokenTtl());
        Set<String> normalizedScopes = normalizeScopes(scopes);

        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .issuer(properties.getIssuer().toString())
                .subject(user.getId().toString())
                .audience(List.of(clientId))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(TENANT_ID_CLAIM, user.getTenant().getId().toString())
                .claim(ROLES_CLAIM, roleNames(user))
                .claim(GROUPS_CLAIM, groupNames(user));

        if (normalizedScopes.contains("email")) {
            builder.claim(EMAIL_CLAIM, user.getEmail());
        }
        if (normalizedScopes.contains("profile")) {
            builder.claim(NAME_CLAIM, user.getDisplayName());
        }

        return encode(builder.build());
    }

    public AccessTokenClaims parseAndValidate(String token) {
        ParsedToken parsed = tokenIntrospectionService.requireActiveUserToken(token);
        return new AccessTokenClaims(
                parsed.userId().orElseThrow(),
                parsed.email().orElseThrow(),
                parsed.tenantId().orElseThrow(),
                parsed.issuedAt(),
                parsed.expiresAt()
        );
    }

    public ParsedToken introspect(String token) {
        return tokenIntrospectionService.introspect(token);
    }

    public JwtSigningAlgorithm signingAlgorithm() {
        return signingKeyService.algorithm();
    }

    public static Set<String> normalizeScopes(Set<String> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return Set.of("openid");
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        normalized.add("openid");
        scopes.stream()
                .map(scope -> scope == null ? "" : scope.trim().toLowerCase())
                .filter(scope -> !scope.isBlank())
                .forEach(normalized::add);
        return normalized;
    }

    public static Set<String> parseScopeString(String scope) {
        if (scope == null || scope.isBlank()) {
            return Set.of("openid", "profile");
        }
        LinkedHashSet<String> parsed = new LinkedHashSet<>();
        for (String part : scope.trim().split("\\s+")) {
            if (!part.isBlank()) {
                parsed.add(part.trim().toLowerCase());
            }
        }
        parsed.add("openid");
        return parsed;
    }

    private String encode(JwtClaimsSet claims) {
        JwsHeader.Builder header = signingKeyService.algorithm() == JwtSigningAlgorithm.RS256
                ? JwsHeader.with(signingKeyService.signatureAlgorithm()).keyId(signingKeyService.keyId())
                : JwsHeader.with(signingKeyService.macAlgorithm());
        return signingKeyService.jwtEncoder()
                .encode(JwtEncoderParameters.from(header.build(), claims))
                .getTokenValue();
    }

    static AccessTokenClaims toClaims(org.springframework.security.oauth2.jwt.Jwt jwt) {
        ParsedToken parsed = ParsedToken.fromJwt(jwt);
        if (parsed.userId().isEmpty() || parsed.email().isEmpty() || parsed.tenantId().isEmpty()) {
            throw new InvalidTokenException("Access token is missing required claims");
        }
        return new AccessTokenClaims(
                parsed.userId().orElseThrow(),
                parsed.email().orElseThrow(),
                parsed.tenantId().orElseThrow(),
                parsed.issuedAt(),
                parsed.expiresAt()
        );
    }

    static javax.crypto.SecretKey buildSecretKey(String configuredSecret) {
        byte[] keyBytes = decodeSecret(configuredSecret);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 256 bits after decoding");
        }
        return new javax.crypto.spec.SecretKeySpec(keyBytes, "HmacSHA256");
    }

    private static byte[] decodeSecret(String configuredSecret) {
        String trimmed = configuredSecret.trim();
        try {
            byte[] decoded = java.util.Base64.getDecoder().decode(trimmed);
            if (decoded.length > 0) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // Fall back to UTF-8 bytes for non-base64 secrets in local dev.
        }
        return trimmed.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
}
