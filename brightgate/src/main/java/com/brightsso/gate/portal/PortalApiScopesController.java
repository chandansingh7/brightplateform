package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.ApiScopeService;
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

import java.util.UUID;

@Controller
@RequestMapping("/portal/api-scopes")
@Validated
public class PortalApiScopesController {

    private final ApiScopeService apiScopeService;
    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalApiScopesController(
            ApiScopeService apiScopeService,
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.apiScopeService = apiScopeService;
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String listScopes(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.API_SCOPES_READ);
        portalSupport.populateModel(model, session, "api-scopes");
        model.addAttribute("scopes", apiScopeService.listByTenant(tenantId));
        model.addAttribute("standardScopes", ApiScopeService.STANDARD_SCOPES);
        return "portal/api-scopes";
    }

    @PostMapping
    public String createScope(
            @RequestParam @NotBlank String scopeName,
            @RequestParam(required = false) String description,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.API_SCOPES_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            var scope = apiScopeService.create(tenantId, scopeName, description);
            auditLogService.record(
                    portalAuthorization.auditContext(request, session),
                    AuditAction.API_SCOPE_CREATED,
                    "api_scope",
                    scope.getId().toString(),
                    "Custom API scope created"
            );
            redirectAttributes.addFlashAttribute("scopeCreated", true);
        } catch (IdentityException | IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/portal/api-scopes";
    }

    @PostMapping("/{id}/delete")
    public String deleteScope(
            @PathVariable UUID id,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.API_SCOPES_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        apiScopeService.delete(id, tenantId);
        auditLogService.record(
                portalAuthorization.auditContext(request, session),
                AuditAction.API_SCOPE_DELETED,
                "api_scope",
                id.toString(),
                "Custom API scope deleted"
        );
        redirectAttributes.addFlashAttribute("scopeDeleted", true);
        return "redirect:/portal/api-scopes";
    }
}
