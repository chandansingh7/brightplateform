package com.brightsso.auth.oauth;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.auth.token.TokenHasher;
import com.brightsso.identity.domain.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class AuthorizationCodeService {

    private final AuthorizationCodeRepository authorizationCodeRepository;
    private final AuthProperties properties;
    private final Clock clock;

    @Autowired
    public AuthorizationCodeService(
            AuthorizationCodeRepository authorizationCodeRepository,
            AuthProperties properties
    ) {
        this(authorizationCodeRepository, properties, Clock.systemUTC());
    }

    AuthorizationCodeService(
            AuthorizationCodeRepository authorizationCodeRepository,
            AuthProperties properties,
            Clock clock
    ) {
        this.authorizationCodeRepository = authorizationCodeRepository;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public String issueCode(
            User user,
            String clientId,
            String redirectUri,
            String scope,
            String codeChallenge,
            String codeChallengeMethod
    ) {
        String code = TokenHasher.generateToken();
        Instant expiresAt = clock.instant().plus(properties.getAuthorizationCodeTtl());

        AuthorizationCode entity = new AuthorizationCode(
                TokenHasher.hash(code),
                user,
                clientId,
                redirectUri,
                scope,
                codeChallenge,
                codeChallengeMethod,
                expiresAt
        );
        authorizationCodeRepository.save(entity);
        return code;
    }

    @Transactional
    public User consumeCode(
            String code,
            String clientId,
            String redirectUri,
            String codeVerifier
    ) {
        AuthorizationCode stored = findCode(code);

        if (stored.isConsumed()) {
            throw new InvalidTokenException("Authorization code has already been used");
        }
        if (stored.isExpired(clock.instant())) {
            throw new InvalidTokenException("Authorization code has expired");
        }
        if (!stored.getClientId().equals(clientId)) {
            throw new InvalidTokenException("Authorization code client mismatch");
        }
        if (!stored.getRedirectUri().equals(redirectUri)) {
            throw new InvalidTokenException("Authorization code redirect_uri mismatch");
        }
        if (stored.getCodeChallenge() != null && !stored.getCodeChallenge().isBlank()) {
            if (codeVerifier == null || codeVerifier.isBlank()) {
                throw new InvalidTokenException("code_verifier is required");
            }
            if (!PkceSupport.verifyS256(codeVerifier, stored.getCodeChallenge())) {
                throw new InvalidTokenException("PKCE verification failed");
            }
        }

        stored.consume();
        return stored.getUser();
    }

    public String scopeForCode(String code) {
        return findCode(code).getScope();
    }

    private AuthorizationCode findCode(String code) {
        if (code == null || code.isBlank()) {
            throw new InvalidTokenException("Authorization code must not be blank");
        }

        return authorizationCodeRepository.findByCodeHashWithUser(TokenHasher.hash(code))
                .orElseThrow(() -> new InvalidTokenException("Authorization code not found"));
    }
}
