package com.brightsso.auth.token;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.auth.jwt.JwtService;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-18T12:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret("test-jwt-secret-with-at-least-32-characters-long");
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        properties.setRefreshTokenTtl(Duration.ofDays(7));

        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                userRepository,
                jwtService,
                properties,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void issueTokensPersistsHashedRefreshTokenAndReturnsPair() {
        User user = userWithTenant();
        when(userRepository.findByIdWithTenantRolesAndGroups(USER_ID)).thenReturn(Optional.of(user));
        when(jwtService.issueAccessToken(user, JwtService.parseScopeString("openid profile"))).thenReturn("access-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IssuedTokens issued = refreshTokenService.issueTokens(user, "brightstatus-local");

        assertEquals("access-token", issued.accessToken());
        assertEquals(NOW.plus(Duration.ofMinutes(15)), issued.accessTokenExpiresAt());
        assertEquals(NOW.plus(Duration.ofDays(7)), issued.refreshTokenExpiresAt());

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertEquals("brightstatus-local", saved.getClientId());
        assertEquals(TokenHasher.hash(issued.refreshToken()), saved.getTokenHash());
        assertEquals("openid profile", saved.getScope());
        assertNotEquals(issued.refreshToken(), saved.getTokenHash());
    }

    @Test
    void rotateRevokesOldTokenAndIssuesNewTokens() {
        User user = userWithTenant();
        String existingRefreshToken = TokenHasher.generateToken();
        RefreshToken stored = new RefreshToken(
                user,
                TokenHasher.hash(existingRefreshToken),
                "brightstatus-local",
                NOW.plus(Duration.ofDays(1)),
                "openid profile email"
        );

        when(refreshTokenRepository.findByTokenHashWithUser(TokenHasher.hash(existingRefreshToken)))
                .thenReturn(Optional.of(stored));
        when(userRepository.findByIdWithTenantRolesAndGroups(USER_ID)).thenReturn(Optional.of(user));
        when(jwtService.issueAccessToken(user, JwtService.parseScopeString("openid profile email"))).thenReturn("new-access-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IssuedTokens rotated = refreshTokenService.rotate(existingRefreshToken, "brightstatus-local");

        assertEquals("new-access-token", rotated.accessToken());
        assertEquals(true, stored.isRevoked());
        assertNotEquals(existingRefreshToken, rotated.refreshToken());
    }

    @Test
    void rotateRejectsExpiredToken() {
        User user = userWithTenant();
        String existingRefreshToken = TokenHasher.generateToken();
        RefreshToken stored = new RefreshToken(
                user,
                TokenHasher.hash(existingRefreshToken),
                "brightstatus-local",
                NOW.minusSeconds(1),
                "openid profile"
        );

        when(refreshTokenRepository.findByTokenHashWithUser(TokenHasher.hash(existingRefreshToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(InvalidTokenException.class, () ->
                refreshTokenService.rotate(existingRefreshToken, "brightstatus-local"));
    }

    @Test
    void revokeMarksTokenAsRevoked() {
        User user = userWithTenant();
        String refreshToken = TokenHasher.generateToken();
        RefreshToken stored = new RefreshToken(
                user,
                TokenHasher.hash(refreshToken),
                "brightstatus-local",
                NOW.plus(Duration.ofDays(1)),
                "openid profile"
        );

        when(refreshTokenRepository.findByTokenHashWithUser(TokenHasher.hash(refreshToken)))
                .thenReturn(Optional.of(stored));

        refreshTokenService.revoke(refreshToken);

        assertEquals(true, stored.isRevoked());
    }

    @Test
    void revokeAllForUserDelegatesToRepository() {
        UUID userId = UUID.randomUUID();

        refreshTokenService.revokeAllForUser(userId);

        verify(refreshTokenRepository).revokeAllActiveForUser(userId);
    }

    private User userWithTenant() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        User user = new User(tenant, "user@example.com", "Jane Doe");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }
}
