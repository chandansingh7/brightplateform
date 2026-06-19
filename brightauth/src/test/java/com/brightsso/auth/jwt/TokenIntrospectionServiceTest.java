package com.brightsso.auth.jwt;

import com.brightsso.auth.config.AuthProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenIntrospectionServiceTest {

    private TokenIntrospectionService tokenIntrospectionService;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret("test-jwt-secret-with-at-least-32-characters-long");
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        JwtSigningKeyService signingKeyService = new JwtSigningKeyService(properties);
        tokenIntrospectionService = new TokenIntrospectionService(signingKeyService);
        jwtService = new JwtService(properties, signingKeyService, tokenIntrospectionService);
    }

    @Test
    void introspectReturnsInactiveForBlankToken() {
        assertFalse(tokenIntrospectionService.introspect(" ").active());
    }

    @Test
    void introspectReturnsActiveForValidUserToken() {
        var tenant = org.mockito.Mockito.mock(com.brightsso.identity.domain.Tenant.class);
        org.mockito.Mockito.when(tenant.getId()).thenReturn(
                java.util.UUID.fromString("00000000-0000-0000-0000-000000000001"));
        var user = new com.brightsso.identity.domain.User(tenant, "svc@example.com", "Service");
        org.springframework.test.util.ReflectionTestUtils.setField(
                user, "id", java.util.UUID.fromString("11111111-1111-1111-1111-111111111111"));

        String token = jwtService.issueAccessToken(user);
        ParsedToken parsed = tokenIntrospectionService.introspect(token);

        assertTrue(parsed.active());
        assertTrue(parsed.userId().isPresent());
    }
}
