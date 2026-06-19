package com.brightsso.auth.token;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.auth.jwt.JwtService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuthProperties properties;
    private final Clock clock;

    @Autowired
    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtService jwtService,
            AuthProperties properties
    ) {
        this(refreshTokenRepository, userRepository, jwtService, properties, Clock.systemUTC());
    }

    RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtService jwtService,
            AuthProperties properties,
            Clock clock
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public IssuedTokens issueTokens(User user, String clientId) {
        return issueTokens(user, clientId, "openid profile");
    }

    @Transactional
    public IssuedTokens issueTokens(User user, String clientId, String scope) {
        String refreshToken = TokenHasher.generateToken();
        Instant now = clock.instant();
        Instant refreshExpiresAt = now.plus(properties.getRefreshTokenTtl());

        RefreshToken entity = new RefreshToken(
                user,
                TokenHasher.hash(refreshToken),
                clientId,
                refreshExpiresAt,
                scope
        );
        refreshTokenRepository.save(entity);

        User userForClaims = userRepository.findByIdWithTenantRolesAndGroups(user.getId()).orElse(user);
        String accessToken = jwtService.issueAccessToken(userForClaims, JwtService.parseScopeString(scope));
        Instant accessExpiresAt = now.plus(properties.getAccessTokenTtl());

        return new IssuedTokens(accessToken, refreshToken, accessExpiresAt, refreshExpiresAt);
    }

    @Transactional
    public RotatedTokens rotateWithUser(String refreshToken, String clientId) {
        RefreshToken stored = findActiveToken(refreshToken);
        if (clientId != null && stored.getClientId() != null && !stored.getClientId().equals(clientId)) {
            throw new InvalidTokenException("Refresh token client mismatch");
        }

        User user = stored.getUser();
        String scope = stored.getScope() != null && !stored.getScope().isBlank()
                ? stored.getScope()
                : "openid profile";
        stored.revoke();
        IssuedTokens tokens = issueTokens(user, clientId != null ? clientId : stored.getClientId(), scope);
        return new RotatedTokens(user, tokens, scope);
    }

    @Transactional
    public IssuedTokens rotate(String refreshToken, String clientId) {
        return rotateWithUser(refreshToken, clientId).tokens();
    }

    @Transactional
    public void revoke(String refreshToken) {
        RefreshToken stored = findStoredToken(refreshToken);
        stored.revoke();
    }

    @Transactional
    public void revokeAllForUser(UUID userId) {
        refreshTokenRepository.revokeAllActiveForUser(userId);
    }

    @Transactional(readOnly = true)
    public java.util.List<RefreshToken> listActiveSessions(UUID userId) {
        return refreshTokenRepository.findActiveByUserId(userId, clock.instant());
    }

    @Transactional
    public void revokeSession(UUID tokenId, UUID userId) {
        RefreshToken token = refreshTokenRepository.findById(tokenId)
                .orElseThrow(() -> new InvalidTokenException("Refresh token not found"));
        if (!token.getUser().getId().equals(userId)) {
            throw new InvalidTokenException("Refresh token not found");
        }
        token.revoke();
    }

    private RefreshToken findActiveToken(String refreshToken) {
        RefreshToken stored = findStoredToken(refreshToken);
        if (!stored.isActive(clock.instant())) {
            throw new InvalidTokenException("Refresh token is expired or revoked");
        }
        return stored;
    }

    private RefreshToken findStoredToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new InvalidTokenException("Refresh token must not be blank");
        }

        return refreshTokenRepository.findByTokenHashWithUser(TokenHasher.hash(refreshToken))
                .orElseThrow(() -> new InvalidTokenException("Refresh token not found"));
    }
}
