package com.brightsso.gate.portal;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.gate.config.GateProperties;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.service.ClientApplicationService;
import com.brightsso.identity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/portal")
public class PortalAuthController {

    private final ClientApplicationService clientApplicationService;
    private final UserService userService;
    private final AuditLogService auditLogService;
    private final PortalAuthService portalAuthService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;
    private final GateProperties gateProperties;

    public PortalAuthController(
            ClientApplicationService clientApplicationService,
            UserService userService,
            AuditLogService auditLogService,
            PortalAuthService portalAuthService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport,
            GateProperties gateProperties
    ) {
        this.clientApplicationService = clientApplicationService;
        this.userService = userService;
        this.auditLogService = auditLogService;
        this.portalAuthService = portalAuthService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
        this.gateProperties = gateProperties;
    }

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(value = "returnUrl", required = false) String returnUrl,
            Model model
    ) {
        if (!gateProperties.isPortalEnabled()) {
            return "redirect:/health";
        }
        if (returnUrl != null && !returnUrl.isBlank()) {
            model.addAttribute("returnUrl", PortalReturnUrl.resolve(returnUrl));
        }
        return "portal/login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "tenantSlug", required = false) String tenantSlug,
            @RequestParam(value = "apiKey", required = false) String apiKey,
            @RequestParam(value = "returnUrl", required = false) String returnUrl,
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        if (!gateProperties.isPortalEnabled()) {
            return "redirect:/health";
        }

        AuditContext auditContext = portalAuthorization.auditContext(request, session);

        if (email != null && !email.isBlank() && password != null && !password.isBlank()) {
            try {
                User user = portalAuthService.authenticate(tenantSlug, email, password);
                portalAuthService.establishSession(session, user);
                auditLogService.record(auditContext, AuditAction.PORTAL_LOGIN_SUCCESS, "user", user.getId().toString(),
                        "Portal login succeeded");
                return "redirect:" + PortalReturnUrl.resolve(returnUrl);
            } catch (AuthException ex) {
                auditLogService.record(auditContext, AuditAction.PORTAL_LOGIN_FAILED, "user", email,
                        "Portal login failed");
                redirectAttributes.addFlashAttribute("error", "Invalid email or password, or no portal access.");
                return "redirect:/portal/login";
            }
        }

        if (gateProperties.isAdminApiKeyConfigured()
                && apiKey != null
                && apiKey.equals(gateProperties.getAdminApiKey())) {
            portalAuthService.establishBootstrapSession(session);
            return "redirect:" + PortalReturnUrl.resolve(returnUrl);
        }

        redirectAttributes.addFlashAttribute("error", "Sign in with your portal account or valid bootstrap API key.");
        return "redirect:/portal/login";
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request, HttpSession session) {
        AuditContext auditContext = portalAuthorization.auditContext(request, session);
        PortalContext context = portalAuthService.currentContext(session);
        if (context != null && context.userId() != null) {
            auditLogService.record(auditContext, AuditAction.PORTAL_LOGOUT, "user", context.userId().toString(),
                    "Portal logout");
        }
        portalAuthService.logout(session);
        return "redirect:/portal/login";
    }

    @PostMapping("/tenant")
    public String switchTenant(@RequestParam UUID tenantId, HttpSession session, HttpServletRequest request) {
        portalAuthService.switchTenant(session, tenantId);
        AuditContext auditContext = portalAuthorization.auditContext(request, session);
        auditLogService.record(auditContext, AuditAction.PORTAL_TENANT_SWITCHED, "tenant", tenantId.toString(),
                "Portal tenant switched");
        return "redirect:/portal";
    }

    @GetMapping
    public String dashboard(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalSupport.populateModel(model, session, "dashboard");
        model.addAttribute("applications", clientApplicationService.listByTenant(tenantId));
        model.addAttribute("userCount", userService.listUsersByTenant(tenantId).size());
        return "portal/index";
    }
}
