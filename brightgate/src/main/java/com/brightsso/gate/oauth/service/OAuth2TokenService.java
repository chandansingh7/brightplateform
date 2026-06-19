package com.brightsso.gate.oauth.service;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.jwt.JwtService;
import com.brightsso.auth.oauth.AuthorizationCodeService;
import com.brightsso.auth.oauth.ClientAssertionService;
import com.brightsso.auth.token.IssuedTokens;
import com.brightsso.auth.token.RefreshTokenService;
import com.brightsso.auth.token.RotatedTokens;
import com.brightsso.gate.oauth.dto.OAuth2TokenResponse;
import com.brightsso.gate.oauth.dto.TokenIntrospectionResponse;
import com.brightsso.gate.oauth.exception.OAuth2Exception;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.auth.jwt.JwtService;
import com.brightsso.auth.jwt.ParsedToken;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.ClientApplicationService;
import org.springframework.stereotype.Service;

@Service
public class OAuth2TokenService {

    private final ClientApplicationService clientApplicationService;
    private final AuthorizationCodeService authorizationCodeService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final AuthProperties authProperties;
    private final AuditLogService auditLogService;
    private final ClientAssertionService clientAssertionService;
    private final UserRepository userRepository;

    public OAuth2TokenService(
            ClientApplicationService clientApplicationService,
            AuthorizationCodeService authorizationCodeService,
            RefreshTokenService refreshTokenService,
            JwtService jwtService,
            AuthProperties authProperties,
            AuditLogService auditLogService,
            ClientAssertionService clientAssertionService,
            UserRepository userRepository
    ) {
        this.clientApplicationService = clientApplicationService;
        this.authorizationCodeService = authorizationCodeService;
        this.refreshTokenService = refreshTokenService;
        this.jwtService = jwtService;
        this.authProperties = authProperties;
        this.auditLogService = auditLogService;
        this.clientAssertionService = clientAssertionService;
        this.userRepository = userRepository;
    }

    public OAuth2TokenResponse exchangeAuthorizationCode(
            String code,
            String redirectUri,
            String clientId,
            String clientSecret,
            String clientAssertionType,
            String clientAssertion,
            String codeVerifier,
            AuditContext auditContext
    ) {
        var client = clientApplicationService.requireEnabledClient(clientId);
        authenticateConfidentialClient(client, clientSecret, clientAssertionType, clientAssertion);
        if (client.isPkceRequired()) {
            clientApplicationService.requirePkce(client, codeVerifier, "S256");
        }
        String scope = authorizationCodeService.scopeForCode(code);
        User user = authorizationCodeService.consumeCode(code, clientId, redirectUri, codeVerifier);
        IssuedTokens tokens = refreshTokenService.issueTokens(user, clientId, scope);
        auditLogService.record(
                new AuditContext(user.getTenant().getId(), user.getId(), auditContext.ipAddress(), auditContext.userAgent()),
                AuditAction.OAUTH_TOKEN_ISSUED,
                "client",
                clientId,
                "Authorization code exchanged"
        );
        return toResponse(user, clientId, tokens, scope, true);
    }

    public OAuth2TokenResponse refreshAccessToken(
            String refreshToken,
            String clientId,
            String clientSecret,
            String clientAssertionType,
            String clientAssertion,
            AuditContext auditContext
    ) {
        var client = clientApplicationService.requireEnabledClient(clientId);
        authenticateConfidentialClient(client, clientSecret, clientAssertionType, clientAssertion);
        RotatedTokens rotated = refreshTokenService.rotateWithUser(refreshToken, clientId);
        User user = rotated.user();
        auditLogService.record(
                new AuditContext(user.getTenant().getId(), user.getId(), auditContext.ipAddress(), auditContext.userAgent()),
                AuditAction.OAUTH_TOKEN_REFRESHED,
                "client",
                clientId,
                "Refresh token rotated"
        );
        return toResponse(user, clientId, rotated.tokens(), rotated.scope(), true);
    }

    public void revokeRefreshToken(String refreshToken, AuditContext auditContext) {
        refreshTokenService.revoke(refreshToken);
        auditLogService.record(
                auditContext,
                AuditAction.OAUTH_TOKEN_REVOKED,
                "token",
                "refresh",
                "Refresh token revoked"
        );
    }

    public OAuth2TokenResponse exchangeAuthorizationCode(
            String code,
            String redirectUri,
            String clientId,
            String codeVerifier
    ) {
        return exchangeAuthorizationCode(code, redirectUri, clientId, null, null, null, codeVerifier, AuditContext.anonymous(null, null));
    }

    public OAuth2TokenResponse refreshAccessToken(String refreshToken, String clientId) {
        return refreshAccessToken(refreshToken, clientId, null, null, null, AuditContext.anonymous(null, null));
    }

    public void revokeRefreshToken(String refreshToken) {
        revokeRefreshToken(refreshToken, AuditContext.anonymous(null, null));
    }

    public OAuth2TokenResponse issueClientCredentialsToken(
            String clientId,
            String clientSecret,
            String clientAssertionType,
            String clientAssertion,
            String scope,
            AuditContext auditContext
    ) {
        ClientApplication client = clientApplicationService.requireEnabledClient(clientId);
        if (!client.isConfidential()) {
            throw new OAuth2Exception("unauthorized_client", "client_credentials requires a confidential client");
        }
        authenticateConfidentialClient(client, clientSecret, clientAssertionType, clientAssertion);
        var scopes = clientApplicationService.resolveAuthorizedScopes(client, scope);
        String accessToken = jwtService.issueClientAccessToken(client, scopes);
        auditLogService.record(
                auditContext,
                AuditAction.OAUTH_CLIENT_CREDENTIALS_ISSUED,
                "client",
                clientId,
                "Client credentials token issued"
        );
        return new OAuth2TokenResponse(
                accessToken,
                "Bearer",
                authProperties.getAccessTokenTtl().toSeconds(),
                null,
                null,
                String.join(" ", scopes)
        );
    }

    public TokenIntrospectionResponse introspectToken(
            String token,
            String clientId,
            String clientSecret,
            String clientAssertionType,
            String clientAssertion,
            AuditContext auditContext
    ) {
        ClientApplication client = clientApplicationService.requireEnabledClient(clientId);
        authenticateConfidentialClient(client, clientSecret, clientAssertionType, clientAssertion);

        ParsedToken parsed = jwtService.introspect(token);
        if (!parsed.active()) {
            return new TokenIntrospectionResponse(false, null, null, null, null, null, null, null, null);
        }

        auditLogService.record(
                auditContext,
                AuditAction.OAUTH_TOKEN_INTROSPECTED,
                "client",
                clientId,
                "Access token introspected"
        );

        return new TokenIntrospectionResponse(
                true,
                parsed.subject(),
                parsed.clientId().orElse(null),
                parsed.scope().orElse(null),
                parsed.grantType().orElse(null),
                authProperties.getIssuer().toString(),
                "Bearer",
                parsed.expiresAt().getEpochSecond(),
                parsed.issuedAt().getEpochSecond()
        );
    }

    public OAuth2TokenResponse toResponse(
            User user,
            String clientId,
            IssuedTokens tokens,
            String scope,
            boolean includeIdToken
    ) {
        User userForClaims = userRepository.findByIdWithTenantRolesAndGroups(user.getId()).orElse(user);
        java.util.Set<String> scopes = JwtService.parseScopeString(scope);
        String idToken = includeIdToken ? jwtService.issueIdToken(userForClaims, clientId, scopes) : null;
        return new OAuth2TokenResponse(
                tokens.accessToken(),
                "Bearer",
                authProperties.getAccessTokenTtl().toSeconds(),
                tokens.refreshToken(),
                idToken,
                scope
        );
    }

    public void requireSupportedGrantType(String grantType) {
        if (!"authorization_code".equals(grantType)
                && !"refresh_token".equals(grantType)
                && !"client_credentials".equals(grantType)) {
            throw new OAuth2Exception("unsupported_grant_type", "Unsupported grant_type: " + grantType);
        }
    }

    private void authenticateConfidentialClient(
            ClientApplication client,
            String clientSecret,
            String clientAssertionType,
            String clientAssertion
    ) {
        if (!client.isConfidential()) {
            return;
        }

        boolean hasAssertion = clientAssertion != null && !clientAssertion.isBlank();
        if (hasAssertion) {
            clientAssertionService.validate(
                    client,
                    clientAssertionType,
                    clientAssertion,
                    authProperties.getIssuer().resolve("/oauth2/token")
            );
            return;
        }

        clientApplicationService.requireClientSecret(client, clientSecret);
    }
}
