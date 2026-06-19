package com.brightsso.gate.oauth.service;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.jwt.JwtService;
import com.brightsso.auth.oauth.AuthorizationCodeService;
import com.brightsso.auth.oauth.ClientAssertionService;
import com.brightsso.auth.token.IssuedTokens;
import com.brightsso.auth.token.RefreshTokenService;
import com.brightsso.auth.token.RotatedTokens;
import com.brightsso.gate.oauth.exception.OAuth2Exception;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.ClientApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuth2TokenServiceTest {

    @Mock
    private ClientApplicationService clientApplicationService;

    @Mock
    private AuthorizationCodeService authorizationCodeService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ClientAssertionService clientAssertionService;

    @Mock
    private UserRepository userRepository;

    private OAuth2TokenService tokenService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret("test-jwt-secret-with-at-least-32-characters-long");
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        tokenService = new OAuth2TokenService(
                clientApplicationService,
                authorizationCodeService,
                refreshTokenService,
                jwtService,
                properties,
                auditLogService,
                clientAssertionService,
                userRepository
        );
    }

    @Test
    void exchangeAuthorizationCodeReturnsBearerTokens() {
        User user = user();
        when(user.getTenant().getId()).thenReturn(UUID.randomUUID());
        IssuedTokens issuedTokens = new IssuedTokens(
                "access-token",
                "refresh-token",
                Instant.now().plusSeconds(900),
                Instant.now().plusSeconds(3600)
        );

        when(authorizationCodeService.scopeForCode("auth-code")).thenReturn("openid profile");
        com.brightsso.identity.domain.ClientApplication client =
                new com.brightsso.identity.domain.ClientApplication("brightstatus-local", "BrightStatus");
        when(clientApplicationService.requireEnabledClient("brightstatus-local")).thenReturn(client);
        when(authorizationCodeService.consumeCode(
                "auth-code",
                "brightstatus-local",
                "http://localhost:8081/login/oauth2/code/brightstatus",
                "verifier"
        )).thenReturn(user);
        when(refreshTokenService.issueTokens(user, "brightstatus-local", "openid profile")).thenReturn(issuedTokens);
        when(userRepository.findByIdWithTenantRolesAndGroups(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.issueIdToken(user, "brightstatus-local", JwtService.parseScopeString("openid profile")))
                .thenReturn("id-token");

        var response = tokenService.exchangeAuthorizationCode(
                "auth-code",
                "http://localhost:8081/login/oauth2/code/brightstatus",
                "brightstatus-local",
                "verifier"
        );

        assertEquals("access-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals("id-token", response.idToken());
        assertEquals("openid profile", response.scope());
    }

    @Test
    void requireSupportedGrantTypeAcceptsClientCredentials() {
        tokenService.requireSupportedGrantType("client_credentials");
    }

    @Test
    void requireSupportedGrantTypeRejectsUnknownGrant() {
        assertThrows(OAuth2Exception.class, () -> tokenService.requireSupportedGrantType("password"));
    }

    private static User user() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        User user = new User(tenant, "user@example.com", "Jane Doe");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
