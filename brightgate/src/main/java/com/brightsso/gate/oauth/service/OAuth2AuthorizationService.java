package com.brightsso.gate.oauth.service;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.federation.FederationAuthenticationService;
import com.brightsso.auth.mfa.MfaService;
import com.brightsso.auth.mfa.MfaType;
import com.brightsso.auth.oauth.AuthorizationCodeService;
import com.brightsso.gate.oauth.LoginSession;
import com.brightsso.gate.oauth.LoginStep;
import com.brightsso.gate.oauth.LoginTenantResolver;
import com.brightsso.gate.oauth.exception.OAuth2Exception;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.service.ClientApplicationService;
import com.brightsso.identity.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Set;
import java.util.UUID;

@Service
public class OAuth2AuthorizationService {

    private final ClientApplicationService clientApplicationService;
    private final AuthorizationCodeService authorizationCodeService;
    private final FederationAuthenticationService federationAuthenticationService;
    private final MfaService mfaService;
    private final UserService userService;
    private final AuditLogService auditLogService;
    private final LoginTenantResolver loginTenantResolver;

    public OAuth2AuthorizationService(
            ClientApplicationService clientApplicationService,
            AuthorizationCodeService authorizationCodeService,
            FederationAuthenticationService federationAuthenticationService,
            MfaService mfaService,
            UserService userService,
            AuditLogService auditLogService,
            LoginTenantResolver loginTenantResolver
    ) {
        this.clientApplicationService = clientApplicationService;
        this.authorizationCodeService = authorizationCodeService;
        this.federationAuthenticationService = federationAuthenticationService;
        this.mfaService = mfaService;
        this.userService = userService;
        this.auditLogService = auditLogService;
        this.loginTenantResolver = loginTenantResolver;
    }

    public URI buildLoginRedirect(HttpSession session, String authorizeQuery) {
        session.setAttribute(LoginSession.AUTHORIZE_QUERY, authorizeQuery);
        loginTenantResolver.bindTenantFromAuthorizeQuery(session, authorizeQuery);
        return URI.create("/login");
    }

    public UUID resolveLoginTenant(HttpSession session) {
        return loginTenantResolver.resolveLoginTenant(session);
    }

    public URI completeAuthorization(
            HttpSession session,
            String responseType,
            String clientId,
            String redirectUri,
            String scope,
            String state,
            String codeChallenge,
            String codeChallengeMethod
    ) {
        ClientApplication client = validateAuthorizeRequest(
                responseType,
                clientId,
                redirectUri,
                scope,
                codeChallenge,
                codeChallengeMethod
        );

        UUID userId = currentUserId(session);
        if (userId == null) {
            throw new OAuth2Exception("login_required", "Interactive login is required");
        }

        User user = userService.getUserById(userId);
        if (!user.getTenant().getId().equals(client.getTenant().getId())) {
            throw new OAuth2Exception("access_denied", "User tenant does not match application tenant");
        }
        Set<String> authorizedScopes = clientApplicationService.resolveAuthorizedScopes(client, scope);

        String code = authorizationCodeService.issueCode(
                user,
                clientId,
                redirectUri,
                String.join(" ", authorizedScopes),
                codeChallenge,
                codeChallengeMethod
        );

        return UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("code", code)
                .queryParam("state", state)
                .build(true)
                .toUri();
    }

    public LoginStep authenticateAndCreateSession(
            HttpSession session,
            String email,
            String password,
            AuditContext auditContext
    ) {
        try {
            UUID tenantId = loginTenantResolver.resolveLoginTenant(session);
            User user = federationAuthenticationService.authenticate(tenantId, email, password);
            auditLogService.record(
                    auditContext,
                    AuditAction.USER_LOGIN_SUCCESS,
                    "user",
                    user.getId().toString(),
                    "Password authentication succeeded"
            );
            return establishSessionAfterAuthentication(session, user);
        } catch (AuthException ex) {
            auditLogService.record(
                    auditContext,
                    AuditAction.USER_LOGIN_FAILED,
                    "user",
                    email,
                    "Password authentication failed"
            );
            throw ex;
        }
    }

    public LoginStep completeAuthenticatedLogin(HttpSession session, User user, AuditContext auditContext) {
        auditLogService.record(
                auditContext,
                AuditAction.USER_LOGIN_SUCCESS,
                "user",
                user.getId().toString(),
                "Authentication succeeded"
        );
        return establishSessionAfterAuthentication(session, user);
    }

    public void verifyMfaAndCreateSession(HttpSession session, String code, AuditContext auditContext) {
        UUID pendingUserId = pendingUserId(session);
        if (pendingUserId == null) {
            throw new OAuth2Exception("invalid_request", "MFA session is not pending");
        }

        try {
            mfaService.verifyLoginCode(pendingUserId, code);
            auditLogService.record(
                    new AuditContext(
                            DefaultTenant.ID,
                            pendingUserId,
                            auditContext.ipAddress(),
                            auditContext.userAgent()
                    ),
                    AuditAction.USER_MFA_VERIFIED,
                    "user",
                    pendingUserId.toString(),
                    "MFA verification succeeded"
            );
            session.setAttribute(LoginSession.USER_ID, pendingUserId.toString());
            session.removeAttribute(LoginSession.MFA_PENDING_USER_ID);
            session.removeAttribute(LoginSession.MFA_TYPE);
        } catch (InvalidCredentialsException ex) {
            auditLogService.record(
                    new AuditContext(
                            DefaultTenant.ID,
                            pendingUserId,
                            auditContext.ipAddress(),
                            auditContext.userAgent()
                    ),
                    AuditAction.USER_MFA_FAILED,
                    "user",
                    pendingUserId.toString(),
                    "MFA verification failed"
            );
            throw ex;
        }
    }

    public void resendMfaCode(HttpSession session) {
        UUID pendingUserId = pendingUserId(session);
        if (pendingUserId == null) {
            throw new OAuth2Exception("invalid_request", "MFA session is not pending");
        }
        MfaType mfaType = pendingMfaType(session);
        if (mfaType != MfaType.EMAIL_OTP && mfaType != MfaType.SMS_OTP) {
            throw new OAuth2Exception("invalid_request", "MFA resend is not supported for this factor");
        }
        User user = userService.getUserById(pendingUserId);
        mfaService.sendLoginOtp(user);
    }

    public URI postLoginRedirect(HttpSession session) {
        Object savedQuery = session.getAttribute(LoginSession.AUTHORIZE_QUERY);
        if (savedQuery instanceof String query && !query.isBlank()) {
            return URI.create("/oauth2/authorize?" + query);
        }
        return URI.create("/login?error=missing_authorize_request");
    }

    public UUID currentUserId(HttpSession session) {
        Object value = session.getAttribute(LoginSession.USER_ID);
        if (value instanceof String userId && !userId.isBlank()) {
            return UUID.fromString(userId);
        }
        return null;
    }

    public UUID pendingUserId(HttpSession session) {
        Object value = session.getAttribute(LoginSession.MFA_PENDING_USER_ID);
        if (value instanceof String userId && !userId.isBlank()) {
            return UUID.fromString(userId);
        }
        return null;
    }

    public MfaType pendingMfaType(HttpSession session) {
        Object value = session.getAttribute(LoginSession.MFA_TYPE);
        if (value instanceof String mfaType && !mfaType.isBlank()) {
            return MfaType.valueOf(mfaType);
        }
        return MfaType.TOTP;
    }

    private LoginStep establishSessionAfterAuthentication(HttpSession session, User user) {
        if (mfaService.isMfaEnabled(user.getId())) {
            MfaType mfaType = mfaService.enabledMfaType(user.getId());
            session.setAttribute(LoginSession.MFA_PENDING_USER_ID, user.getId().toString());
            session.setAttribute(LoginSession.MFA_TYPE, mfaType.name());
            session.removeAttribute(LoginSession.USER_ID);
            if (mfaType == MfaType.EMAIL_OTP || mfaType == MfaType.SMS_OTP) {
                mfaService.sendLoginOtp(user);
            }
            return LoginStep.MFA_REQUIRED;
        }

        session.setAttribute(LoginSession.USER_ID, user.getId().toString());
        session.removeAttribute(LoginSession.MFA_PENDING_USER_ID);
        session.removeAttribute(LoginSession.MFA_TYPE);
        return LoginStep.COMPLETED;
    }

    private ClientApplication validateAuthorizeRequest(
            String responseType,
            String clientId,
            String redirectUri,
            String scope,
            String codeChallenge,
            String codeChallengeMethod
    ) {
        if (!"code".equals(responseType)) {
            throw new OAuth2Exception("unsupported_response_type", "Only response_type=code is supported");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new OAuth2Exception("invalid_request", "client_id is required");
        }
        if (redirectUri == null || redirectUri.isBlank()) {
            throw new OAuth2Exception("invalid_request", "redirect_uri is required");
        }
        if (scope == null || scope.isBlank()) {
            throw new OAuth2Exception("invalid_request", "scope is required");
        }
        if (codeChallengeMethod == null || codeChallengeMethod.isBlank()) {
            throw new OAuth2Exception("invalid_request", "code_challenge_method is required");
        }

        ClientApplication client = clientApplicationService.requireEnabledClient(clientId);
        clientApplicationService.validateRedirectUri(client, redirectUri);
        clientApplicationService.resolveAuthorizedScopes(client, scope);
        if (client.isPkceRequired()) {
            clientApplicationService.requirePkce(client, codeChallenge, codeChallengeMethod);
        } else if (codeChallenge != null && !codeChallenge.isBlank()) {
            clientApplicationService.requirePkce(client, codeChallenge, codeChallengeMethod);
        }
        return client;
    }
}
