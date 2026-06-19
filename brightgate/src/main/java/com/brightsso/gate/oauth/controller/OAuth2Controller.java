package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.jwt.JwtService;
import com.brightsso.auth.jwt.ParsedToken;
import com.brightsso.gate.oauth.dto.OAuth2TokenResponse;
import com.brightsso.gate.oauth.dto.OpenIdConfigurationResponse;
import com.brightsso.gate.oauth.dto.TokenIntrospectionResponse;
import com.brightsso.gate.oauth.dto.UserInfoResponse;
import com.brightsso.gate.oauth.exception.OAuth2Exception;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.oauth.service.OAuth2TokenService;
import com.brightsso.gate.oauth.service.OAuthConsentService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Set;

@RestController
@Tag(name = "OAuth2 / OIDC", description = "OpenID Connect provider endpoints")
public class OAuth2Controller {

    private final OAuth2AuthorizationService authorizationService;
    private final OAuth2TokenService tokenService;
    private final OAuthConsentService consentService;
    private final JwtService jwtService;
    private final UserService userService;
    private final AuthProperties authProperties;

    public OAuth2Controller(
            OAuth2AuthorizationService authorizationService,
            OAuth2TokenService tokenService,
            OAuthConsentService consentService,
            JwtService jwtService,
            UserService userService,
            AuthProperties authProperties
    ) {
        this.authorizationService = authorizationService;
        this.tokenService = tokenService;
        this.consentService = consentService;
        this.jwtService = jwtService;
        this.userService = userService;
        this.authProperties = authProperties;
    }

    @GetMapping("/oauth2/authorize")
    @Operation(summary = "Authorization endpoint", description = "Starts OAuth2 authorization code + PKCE flow. Redirects to login if no session.")
    public void authorize(
            @RequestParam("response_type") String responseType,
            @RequestParam("client_id") String clientId,
            @RequestParam("redirect_uri") String redirectUri,
            @RequestParam("scope") String scope,
            @RequestParam("state") String state,
            @RequestParam("code_challenge") String codeChallenge,
            @RequestParam(value = "code_challenge_method", defaultValue = "S256") String codeChallengeMethod,
            HttpServletRequest request,
            HttpSession session,
            HttpServletResponse response
    ) throws IOException {
        if (authorizationService.currentUserId(session) == null) {
            URI loginRedirect = authorizationService.buildLoginRedirect(session, request.getQueryString());
            response.sendRedirect(loginRedirect.toString());
            return;
        }

        if (!consentService.hasConsent(session, clientId, scope)) {
            String query = request.getQueryString();
            if (query != null && !query.isBlank()) {
                session.setAttribute(com.brightsso.gate.oauth.LoginSession.AUTHORIZE_QUERY, query);
            }
            response.sendRedirect("/oauth2/consent");
            return;
        }

        URI clientRedirect = authorizationService.completeAuthorization(
                session,
                responseType,
                clientId,
                redirectUri,
                scope,
                state,
                codeChallenge,
                codeChallengeMethod
        );
        response.sendRedirect(clientRedirect.toString());
    }

    @PostMapping(value = "/oauth2/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @Operation(
            summary = "Token endpoint",
            description = "Exchange authorization code, refresh token, or client credentials for access tokens."
    )
    @ApiResponse(responseCode = "200", description = "Token response")
    public OAuth2TokenResponse token(
            @RequestParam("grant_type") String grantType,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "redirect_uri", required = false) String redirectUri,
            @RequestParam("client_id") String clientId,
            @RequestParam(value = "client_secret", required = false) String clientSecret,
            @RequestParam(value = "client_assertion_type", required = false) String clientAssertionType,
            @RequestParam(value = "client_assertion", required = false) String clientAssertion,
            @RequestParam(value = "code_verifier", required = false) String codeVerifier,
            @RequestParam(value = "refresh_token", required = false) String refreshToken,
            @RequestParam(value = "scope", required = false) String scope,
            HttpServletRequest request
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        tokenService.requireSupportedGrantType(grantType);

        if ("client_credentials".equals(grantType)) {
            requireNonBlank(scope, "scope is required");
            return tokenService.issueClientCredentialsToken(
                    clientId, clientSecret, clientAssertionType, clientAssertion, scope, auditContext);
        }

        if ("authorization_code".equals(grantType)) {
            requireNonBlank(code, "code is required");
            requireNonBlank(redirectUri, "redirect_uri is required");
            return tokenService.exchangeAuthorizationCode(
                    code, redirectUri, clientId, clientSecret, clientAssertionType, clientAssertion, codeVerifier, auditContext);
        }

        if ("refresh_token".equals(grantType)) {
            requireNonBlank(refreshToken, "refresh_token is required");
            return tokenService.refreshAccessToken(
                    refreshToken, clientId, clientSecret, clientAssertionType, clientAssertion, auditContext);
        }

        throw new OAuth2Exception("unsupported_grant_type", "Unsupported grant_type: " + grantType);
    }

    @PostMapping(value = "/oauth2/introspect", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @Operation(summary = "Token introspection", description = "RFC 7662 — validate token active state and claims.")
    public TokenIntrospectionResponse introspect(
            @RequestParam("token") String token,
            @RequestParam("client_id") String clientId,
            @RequestParam(value = "client_secret", required = false) String clientSecret,
            @RequestParam(value = "client_assertion_type", required = false) String clientAssertionType,
            @RequestParam(value = "client_assertion", required = false) String clientAssertion,
            HttpServletRequest request
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        return tokenService.introspectToken(
                token, clientId, clientSecret, clientAssertionType, clientAssertion, auditContext);
    }

    @PostMapping(value = "/oauth2/revoke", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @Operation(summary = "Revoke refresh token")
    public ResponseEntity<Void> revoke(
            @RequestParam("token") String token,
            HttpServletRequest request
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        tokenService.revokeRefreshToken(token, auditContext);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/userinfo")
    @Operation(summary = "OIDC UserInfo", description = "Returns claims for the authenticated user.")
    @SecurityRequirement(name = "bearerAuth")
    public UserInfoResponse userInfo(
            @Parameter(description = "Bearer access token")
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        ParsedToken parsed = jwtService.introspect(token);
        if (!parsed.active() || parsed.userId().isEmpty()) {
            throw new OAuth2Exception("invalid_token", "Invalid or expired access token");
        }

        Set<String> scopes = parsed.scope()
                .map(JwtService::parseScopeString)
                .orElse(Set.of("openid"));
        var user = userService.getUserById(parsed.userId().orElseThrow());

        return new UserInfoResponse(
                parsed.userId().orElseThrow().toString(),
                scopes.contains("email") ? user.getEmail() : null,
                scopes.contains("profile") ? user.getDisplayName() : null,
                parsed.tenantId().orElse(user.getTenant().getId()).toString()
        );
    }

    @GetMapping("/.well-known/openid-configuration")
    @Operation(summary = "OIDC discovery document")
    public OpenIdConfigurationResponse openIdConfiguration() {
        String issuer = authProperties.getIssuer().toString();
        String signingAlg = jwtService.signingAlgorithm().name();
        return new OpenIdConfigurationResponse(
                issuer,
                issuer + "/oauth2/authorize",
                issuer + "/oauth2/token",
                issuer + "/userinfo",
                issuer + "/oauth2/revoke",
                issuer + "/.well-known/jwks.json",
                issuer + "/oauth2/introspect",
                issuer + "/oauth2/logout",
                List.of("code"),
                List.of("authorization_code", "refresh_token", "client_credentials"),
                List.of("S256"),
                List.of("openid", "profile", "email"),
                List.of("public"),
                List.of(signingAlg),
                List.of("client_secret_post", "client_secret_basic", "private_key_jwt", "none")
        );
    }

    private static void requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new OAuth2Exception("invalid_request", message);
        }
    }

    private static String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new OAuth2Exception("invalid_token", "Authorization header must use Bearer scheme");
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        if (token.isBlank()) {
            throw new OAuth2Exception("invalid_token", "Bearer token must not be blank");
        }
        return token;
    }
}
