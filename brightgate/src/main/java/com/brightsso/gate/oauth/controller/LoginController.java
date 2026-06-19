package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.gate.oauth.LoginStep;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.service.HomeRealmDiscoveryService;
import com.brightsso.identity.service.IdentityProviderService;
import com.brightsso.identity.service.TenantBrandingService;
import com.brightsso.identity.service.TenantBrandingView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class LoginController {

    private final OAuth2AuthorizationService authorizationService;
    private final IdentityProviderService identityProviderService;
    private final TenantBrandingService tenantBrandingService;
    private final HomeRealmDiscoveryService homeRealmDiscoveryService;

    public LoginController(
            OAuth2AuthorizationService authorizationService,
            IdentityProviderService identityProviderService,
            TenantBrandingService tenantBrandingService,
            HomeRealmDiscoveryService homeRealmDiscoveryService
    ) {
        this.authorizationService = authorizationService;
        this.identityProviderService = identityProviderService;
        this.tenantBrandingService = tenantBrandingService;
        this.homeRealmDiscoveryService = homeRealmDiscoveryService;
    }

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "message", required = false) String message,
            HttpSession session,
            Model model
    ) {
        if (error != null) {
            model.addAttribute("error", resolveLoginError(error));
        }
        if (message != null) {
            model.addAttribute("message", resolveLoginMessage(message));
        }

        UUID tenantId = authorizationService.resolveLoginTenant(session);
        List<IdentityProvider> providers = identityProviderService.listEnabledByTenant(tenantId);
        model.addAttribute("oidcProviders", filterProviders(providers, IdentityProviderType.OIDC));
        model.addAttribute("samlProviders", filterProviders(providers, IdentityProviderType.SAML));
        TenantBrandingView branding = tenantBrandingService.resolve(tenantId);
        model.addAttribute("branding", branding);
        return "login";
    }

    @GetMapping("/login/idp-hint")
    @ResponseBody
    public Map<String, String> idpHint(
            @RequestParam("email") String email,
            HttpSession session
    ) {
        UUID tenantId = authorizationService.resolveLoginTenant(session);
        return homeRealmDiscoveryService.resolveProvider(tenantId, email)
                .map(HomeRealmDiscoveryService::toResponse)
                .orElse(Map.of());
    }

    @PostMapping("/login")
    public void login(
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            HttpServletRequest request,
            HttpSession session,
            HttpServletResponse response
    ) throws IOException {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );

        try {
            LoginStep step = authorizationService.authenticateAndCreateSession(session, email, password, auditContext);
            if (step == LoginStep.MFA_REQUIRED) {
                response.sendRedirect("/login/mfa");
                return;
            }
        } catch (AuthException ex) {
            response.sendRedirect("/login?error=invalid_credentials");
            return;
        }

        URI redirect = authorizationService.postLoginRedirect(session);
        response.sendRedirect(redirect.toString());
    }

    private static List<Map<String, String>> filterProviders(
            List<IdentityProvider> providers,
            IdentityProviderType type
    ) {
        return providers.stream()
                .filter(provider -> provider.getProviderType() == type)
                .map(provider -> Map.of(
                        "id", provider.getId().toString(),
                        "name", provider.getName()
                ))
                .collect(Collectors.toList());
    }

    private static String resolveLoginError(String error) {
        return switch (error) {
            case "invalid_credentials" -> "Invalid email or password.";
            case "external_login_failed" -> "External sign-in failed. Try again or use another method.";
            case "missing_mfa_session" -> "Your MFA session expired. Sign in again.";
            default -> "Unable to continue login flow. Start again from your application.";
        };
    }

    private static String resolveLoginMessage(String message) {
        return switch (message) {
            case "signed_out" -> "You have been signed out.";
            default -> message;
        };
    }
}
