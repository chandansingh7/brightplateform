package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.ScimBearerTokenService;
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
@RequestMapping("/portal/scim-tokens")
@Validated
public class PortalScimTokensController {

    private final ScimBearerTokenService scimBearerTokenService;
    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalScimTokensController(
            ScimBearerTokenService scimBearerTokenService,
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.scimBearerTokenService = scimBearerTokenService;
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String listTokens(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.SCIM_TOKENS_READ);
        portalSupport.populateModel(model, session, "scim-tokens");
        model.addAttribute("tokens", scimBearerTokenService.listByTenant(tenantId));
        model.addAttribute("scimBaseUrl", portalSupport.issuer() + "/scim/v2");
        return "portal/scim-tokens";
    }

    @PostMapping
    public String issueToken(
            @RequestParam @NotBlank String name,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.SCIM_TOKENS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        ScimBearerTokenService.IssuedScimToken issued = scimBearerTokenService.issue(tenantId, name);
        auditLogService.record(
                portalAuthorization.auditContext(request, session),
                AuditAction.SCIM_TOKEN_ISSUED,
                "scim_token",
                issued.token().getId().toString(),
                "SCIM token issued via portal"
        );
        redirectAttributes.addFlashAttribute("plainTextToken", issued.plainTextToken());
        redirectAttributes.addFlashAttribute("tokenIssued", true);
        return "redirect:/portal/scim-tokens";
    }

    @PostMapping("/{id}/revoke")
    public String revokeToken(
            @PathVariable UUID id,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.SCIM_TOKENS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        scimBearerTokenService.revoke(id, tenantId);
        auditLogService.record(
                portalAuthorization.auditContext(request, session),
                AuditAction.SCIM_TOKEN_REVOKED,
                "scim_token",
                id.toString(),
                "SCIM token revoked via portal"
        );
        redirectAttributes.addFlashAttribute("tokenRevoked", true);
        return "redirect:/portal/scim-tokens";
    }
}
