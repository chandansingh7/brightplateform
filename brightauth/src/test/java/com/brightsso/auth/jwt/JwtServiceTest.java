package com.brightsso.auth.jwt;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import javax.crypto.SecretKey;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtServiceTest {

    private static final String JWT_SECRET = "test-jwt-secret-with-at-least-32-characters-long";
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret(JWT_SECRET);
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        JwtSigningKeyService signingKeyService = new JwtSigningKeyService(properties);
        TokenIntrospectionService introspectionService = new TokenIntrospectionService(signingKeyService);
        jwtService = new JwtService(properties, signingKeyService, introspectionService);
    }

    @Test
    void issueAndParseAccessTokenRoundTrip() {
        User user = userWithTenant();

        String token = jwtService.issueAccessToken(user);
        AccessTokenClaims claims = jwtService.parseAndValidate(token);

        assertEquals(USER_ID, claims.userId());
        assertEquals("user@example.com", claims.email());
        assertEquals(TENANT_ID, claims.tenantId());
        assertTrue(claims.expiresAt().isAfter(claims.issuedAt()));
    }

    @Test
    void introspectReturnsInactiveForInvalidToken() {
        ParsedToken parsed = jwtService.introspect("not-a-token");
        assertFalse(parsed.active());
    }

    @Test
    void parseAndValidateRejectsTamperedToken() {
        User user = userWithTenant();
        String token = jwtService.issueAccessToken(user);

        assertThrows(InvalidTokenException.class, () -> jwtService.parseAndValidate(token + "tampered"));
    }

    @Test
    void parseAndValidateRejectsExpiredToken() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret(JWT_SECRET);
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        JwtSigningKeyService signingKeyService = new JwtSigningKeyService(properties);
        TokenIntrospectionService introspectionService = new TokenIntrospectionService(signingKeyService);
        JwtService signingService = new JwtService(properties, signingKeyService, introspectionService);

        SecretKey secretKey = JwtService.buildSecretKey(JWT_SECRET);
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey.getEncoded()));
        Instant issuedAt = Instant.now().minusSeconds(120);
        Instant expiresAt = Instant.now().minusSeconds(60);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("http://localhost:8080")
                .subject(USER_ID.toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim(JwtService.EMAIL_CLAIM, "user@example.com")
                .claim(JwtService.TENANT_ID_CLAIM, TENANT_ID.toString())
                .build();

        String expiredToken = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)
        ).getTokenValue();

        assertThrows(InvalidTokenException.class, () -> signingService.parseAndValidate(expiredToken));
    }

    @Test
    void toClaimsRejectsMissingEmail() {
        org.springframework.security.oauth2.jwt.Jwt jwt = mock(org.springframework.security.oauth2.jwt.Jwt.class);
        when(jwt.getSubject()).thenReturn(USER_ID.toString());
        when(jwt.getClaimAsString(JwtService.EMAIL_CLAIM)).thenReturn(null);
        when(jwt.getClaimAsString(JwtService.TENANT_ID_CLAIM)).thenReturn(TENANT_ID.toString());
        when(jwt.getIssuedAt()).thenReturn(Instant.now());
        when(jwt.getExpiresAt()).thenReturn(Instant.now().plusSeconds(60));

        assertThrows(InvalidTokenException.class, () -> JwtService.toClaims(jwt));
    }

    @Test
    void buildSecretKeyRejectsShortSecret() {
        assertThrows(IllegalArgumentException.class, () -> JwtService.buildSecretKey("short"));
    }

    private static User userWithTenant() {
        Tenant tenant = mock(Tenant.class);
        when(tenant.getId()).thenReturn(TENANT_ID);

        User user = new User(tenant, "user@example.com", "Test User");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }
}
