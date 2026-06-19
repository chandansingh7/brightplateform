package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.ApiScopeService;
import com.brightsso.identity.service.ClientApplicationService;
import com.brightsso.identity.service.ClientRegistrationResult;
import com.brightsso.identity.service.RegisterClientCommand;
import com.brightsso.identity.service.UpdateClientCommand;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/portal/applications")
@Validated
public class PortalApplicationsController {

    private final ClientApplicationService clientApplicationService;
    private final ApiScopeService apiScopeService;
    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalApplicationsController(
            ClientApplicationService clientApplicationService,
            ApiScopeService apiScopeService,
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.clientApplicationService = clientApplicationService;
        this.apiScopeService = apiScopeService;
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String applications(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_READ);
        portalSupport.populateModel(model, session, "applications");
        model.addAttribute("applications", clientApplicationService.listByTenant(tenantId));
        return "portal/applications";
    }

    @GetMapping("/new")
    public String newApplicationForm(HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_WRITE);
        portalSupport.populateModel(model, session, "applications");
        model.addAttribute("pageTitle", "Register application");
        model.addAttribute("customScopes", apiScopeService.listByTenant(portalAuthorization.currentTenantId(session)));
        return "portal/application-form";
    }

    @PostMapping
    public String createApplication(
            @RequestParam @NotBlank String name,
            @RequestParam(defaultValue = "public") String clientType,
            @RequestParam @NotBlank String redirectUris,
            @RequestParam(required = false) List<String> scopes,
            @RequestParam(required = false) String clientPublicKeyPem,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        AuditContext auditContext = portalAuthorization.auditContext(request, session);
        try {
            ClientRegistrationResult result = clientApplicationService.registerClient(new RegisterClientCommand(
                    tenantId, name, "confidential".equals(clientType),
                    PortalSupport.parseRedirectUris(redirectUris), PortalSupport.resolveScopes(scopes),
                    PortalSupport.blankToNull(clientPublicKeyPem)
            ));
            auditLogService.record(auditContext, AuditAction.CLIENT_REGISTERED, "client",
                    result.client().getClientId(), "Application registered via developer portal");
            redirectAttributes.addFlashAttribute("plainTextSecret", result.plainTextSecret());
            redirectAttributes.addFlashAttribute("created", true);
            return "redirect:/portal/applications/" + result.client().getId();
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/applications/new";
        }
    }

    @GetMapping("/{id}")
    public String applicationDetail(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_READ);
        portalSupport.populateModel(model, session, "applications");
        ClientApplication application = clientApplicationService.getByIdAndTenant(id, tenantId);
        String issuer = portalSupport.issuer();
        model.addAttribute("clientApp", application);
        model.addAttribute("issuer", issuer);
        model.addAttribute("discoveryUrl", issuer + "/.well-known/openid-configuration");
        model.addAttribute("authorizeUrl", issuer + "/oauth2/authorize");
        model.addAttribute("tokenUrl", issuer + "/oauth2/token");
        model.addAttribute("scopesText", String.join(" ", application.getScopes()));
        model.addAttribute("redirectUrisText", String.join("\n", application.getRedirectUris()));
        model.addAttribute("primaryRedirectUri", application.getRedirectUris().stream().findFirst()
                .orElse("https://your-app.example/login/oauth2/code/" + application.getClientId()));
        model.addAttribute("jwtSecretEnvVar", PortalSupport.JWT_SECRET_ENV_VAR);
        model.addAttribute("integrationSnippet", buildIntegrationSnippet(application, issuer));
        return "portal/application-detail";
    }

    @GetMapping("/{id}/edit")
    public String editApplicationForm(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_WRITE);
        portalSupport.populateModel(model, session, "applications");
        ClientApplication application = clientApplicationService.getByIdAndTenant(id, tenantId);
        model.addAttribute("clientApp", application);
        model.addAttribute("pageTitle", "Edit application");
        model.addAttribute("redirectUrisText", String.join("\n", application.getRedirectUris()));
        model.addAttribute("customScopes", apiScopeService.listByTenant(tenantId));
        return "portal/application-form";
    }

    @PostMapping("/{id}")
    public String updateApplication(
            @PathVariable UUID id,
            @RequestParam @NotBlank String name,
            @RequestParam @NotBlank String redirectUris,
            @RequestParam(required = false) List<String> scopes,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(required = false) String clientPublicKeyPem,
            @RequestParam(required = false) Boolean clearPublicKey,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            clientApplicationService.updateClient(id, tenantId, new UpdateClientCommand(
                    name, PortalSupport.parseRedirectUris(redirectUris), PortalSupport.resolveScopes(scopes),
                    enabled != null && enabled, PortalSupport.blankToNull(clientPublicKeyPem),
                    clearPublicKey != null && clearPublicKey
            ));
            auditLogService.record(portalAuthorization.auditContext(request, session),
                    AuditAction.CLIENT_UPDATED, "client", id.toString(), "Application updated via developer portal");
            redirectAttributes.addFlashAttribute("updated", true);
            return "redirect:/portal/applications/" + id;
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/applications/" + id + "/edit";
        }
    }

    @PostMapping("/{id}/regenerate-secret")
    public String regenerateSecret(
            @PathVariable UUID id,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            ClientRegistrationResult result = clientApplicationService.regenerateSecret(id, tenantId);
            auditLogService.record(portalAuthorization.auditContext(request, session),
                    AuditAction.CLIENT_SECRET_REGENERATED, "client", result.client().getClientId(),
                    "Client secret regenerated via developer portal");
            redirectAttributes.addFlashAttribute("plainTextSecret", result.plainTextSecret());
            redirectAttributes.addFlashAttribute("secretRegenerated", true);
            return "redirect:/portal/applications/" + id;
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/applications/" + id;
        }
    }

    @PostMapping("/{id}/clear-public-key")
    public String clearPublicKey(
            @PathVariable UUID id,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.APPLICATIONS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            ClientApplication client = clientApplicationService.getByIdAndTenant(id, tenantId);
            clientApplicationService.updateClient(id, tenantId, new UpdateClientCommand(
                    client.getName(), client.getRedirectUris(), client.getScopes(),
                    client.isEnabled(), null, true
            ));
            redirectAttributes.addFlashAttribute("publicKeyCleared", true);
            return "redirect:/portal/applications/" + id;
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/applications/" + id;
        }
    }

    static String buildIntegrationSnippet(ClientApplication application, String issuer) {
        String redirectUri = application.getRedirectUris().stream().findFirst()
                .orElse("https://your-app.example/login/oauth2/code/" + application.getClientId());
        return """
                bright:
                  plateform:
                    issuer: %s
                    client-id: %s
                    redirect-uri: %s
                    jwt-secret: %s
                """.formatted(issuer, application.getClientId(), redirectUri, PortalSupport.JWT_SECRET_ENV_VAR);
    }
}
