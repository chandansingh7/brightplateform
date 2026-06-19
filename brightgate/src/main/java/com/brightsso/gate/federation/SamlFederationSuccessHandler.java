package com.brightsso.gate.federation;

import com.brightsso.gate.oauth.LoginStep;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.service.ExternalIdentityProvisioningService;
import com.brightsso.identity.service.IdentityProviderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.saml2.provider.service.authentication.Saml2AuthenticatedPrincipal;
import org.springframework.security.saml2.provider.service.authentication.Saml2Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@Component
public class SamlFederationSuccessHandler implements AuthenticationSuccessHandler {

    private final IdentityProviderService identityProviderService;
    private final ExternalIdentityProvisioningService provisioningService;
    private final OAuth2AuthorizationService authorizationService;

    public SamlFederationSuccessHandler(
            IdentityProviderService identityProviderService,
            ExternalIdentityProvisioningService provisioningService,
            OAuth2AuthorizationService authorizationService
    ) {
        this.identityProviderService = identityProviderService;
        this.provisioningService = provisioningService;
        this.authorizationService = authorizationService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        if (!(authentication instanceof Saml2Authentication samlAuthentication)) {
            response.sendRedirect("/login?error=external_login_failed");
            return;
        }

        Saml2AuthenticatedPrincipal principal = (Saml2AuthenticatedPrincipal) samlAuthentication.getPrincipal();
        UUID providerId = UUID.fromString(principal.getRelyingPartyRegistrationId());
        IdentityProvider provider = identityProviderService.getEnabledById(providerId);
        if (provider.getProviderType() != IdentityProviderType.SAML) {
            response.sendRedirect("/login?error=external_login_failed");
            return;
        }

        String subject = principal.getName();
        String email = firstNonBlank(
                attribute(principal, "email"),
                attribute(principal, "mail"),
                attribute(principal, "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/emailaddress"),
                subject
        );
        String displayName = firstNonBlank(
                attribute(principal, "displayName"),
                attribute(principal, "name"),
                attribute(principal, "cn"),
                email
        );

        HttpSession session = request.getSession(true);
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );

        try {
            User user = provisioningService.resolveExternalUser(provider, subject, email, displayName);
            LoginStep step = authorizationService.completeAuthenticatedLogin(session, user, auditContext);
            if (step == LoginStep.MFA_REQUIRED) {
                response.sendRedirect("/login/mfa");
                return;
            }
        } catch (RuntimeException ex) {
            response.sendRedirect("/login?error=external_login_failed");
            return;
        }

        URI redirect = authorizationService.postLoginRedirect(session);
        response.sendRedirect(redirect.toString());
    }

    private static String attribute(Saml2AuthenticatedPrincipal principal, String name) {
        List<Object> values = principal.getAttribute(name);
        if (values == null || values.isEmpty()) {
            return null;
        }
        Object value = values.get(0);
        return value == null ? null : value.toString();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
