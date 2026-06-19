package com.brightsso.auth.oauth;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.auth.token.TokenHasher;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorizationCodeServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-18T12:00:00Z");
    private static final String CLIENT_ID = "brightstatus-local";
    private static final String REDIRECT_URI = "http://localhost:8081/login/oauth2/code/brightstatus";
    private static final String CODE_VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CODE_CHALLENGE = PkceSupport.createS256Challenge(CODE_VERIFIER);

    @Mock
    private AuthorizationCodeRepository authorizationCodeRepository;

    private AuthorizationCodeService authorizationCodeService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret("test-jwt-secret-with-at-least-32-characters-long");
        properties.setAuthorizationCodeTtl(Duration.ofMinutes(5));

        authorizationCodeService = new AuthorizationCodeService(
                authorizationCodeRepository,
                properties,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void issueCodePersistsHashedAuthorizationCode() {
        User user = user();
        when(authorizationCodeRepository.save(any(AuthorizationCode.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String code = authorizationCodeService.issueCode(
                user,
                CLIENT_ID,
                REDIRECT_URI,
                "openid profile",
                CODE_CHALLENGE,
                "S256"
        );

        ArgumentCaptor<AuthorizationCode> captor = ArgumentCaptor.forClass(AuthorizationCode.class);
        verify(authorizationCodeRepository).save(captor.capture());
        AuthorizationCode saved = captor.getValue();
        assertEquals(TokenHasher.hash(code), saved.getCodeHash());
        assertEquals("openid profile", saved.getScope());
    }

    @Test
    void consumeCodeReturnsUserWhenPkceMatches() {
        User user = user();
        String code = TokenHasher.generateToken();
        AuthorizationCode stored = new AuthorizationCode(
                TokenHasher.hash(code),
                user,
                CLIENT_ID,
                REDIRECT_URI,
                "openid profile",
                CODE_CHALLENGE,
                "S256",
                NOW.plus(Duration.ofMinutes(5))
        );

        when(authorizationCodeRepository.findByCodeHashWithUser(TokenHasher.hash(code)))
                .thenReturn(Optional.of(stored));

        User consumed = authorizationCodeService.consumeCode(code, CLIENT_ID, REDIRECT_URI, CODE_VERIFIER);

        assertEquals(user, consumed);
        assertEquals(true, stored.isConsumed());
    }

    @Test
    void consumeCodeRejectsInvalidPkceVerifier() {
        User user = user();
        String code = TokenHasher.generateToken();
        AuthorizationCode stored = new AuthorizationCode(
                TokenHasher.hash(code),
                user,
                CLIENT_ID,
                REDIRECT_URI,
                "openid profile",
                CODE_CHALLENGE,
                "S256",
                NOW.plus(Duration.ofMinutes(5))
        );

        when(authorizationCodeRepository.findByCodeHashWithUser(TokenHasher.hash(code)))
                .thenReturn(Optional.of(stored));

        assertThrows(InvalidTokenException.class, () ->
                authorizationCodeService.consumeCode(code, CLIENT_ID, REDIRECT_URI, "wrong-verifier"));
    }

    private static User user() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        User user = new User(tenant, "user@example.com", "Jane Doe");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
