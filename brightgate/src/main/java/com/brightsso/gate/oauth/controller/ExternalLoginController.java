package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.federation.OidcBrokerService;
import com.brightsso.gate.oauth.LoginStep;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.domain.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;

@Controller
public class ExternalLoginController {

    private final OidcBrokerService oidcBrokerService;
    private final OAuth2AuthorizationService authorizationService;

    public ExternalLoginController(
            OidcBrokerService oidcBrokerService,
            OAuth2AuthorizationService authorizationService
    ) {
        this.oidcBrokerService = oidcBrokerService;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/login/external/{id}")
    public void beginExternalLogin(
            @PathVariable UUID id,
            HttpSession session,
            HttpServletResponse response
    ) throws IOException {
        URI redirect = oidcBrokerService.beginLogin(id, session);
        response.sendRedirect(redirect.toString());
    }

    @GetMapping("/login/external/{id}/callback")
    public void finishExternalLogin(
            @PathVariable UUID id,
            @RequestParam("code") String code,
            @RequestParam("state") String state,
            HttpServletRequest request,
            HttpSession session,
            HttpServletResponse response
    ) throws IOException {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );

        try {
            User user = oidcBrokerService.finishLogin(id, code, state, session);
            LoginStep step = authorizationService.completeAuthenticatedLogin(session, user, auditContext);
            if (step == LoginStep.MFA_REQUIRED) {
                response.sendRedirect("/login/mfa");
                return;
            }
        } catch (AuthException ex) {
            response.sendRedirect("/login?error=external_login_failed");
            return;
        }

        URI redirect = authorizationService.postLoginRedirect(session);
        response.sendRedirect(redirect.toString());
    }
}
