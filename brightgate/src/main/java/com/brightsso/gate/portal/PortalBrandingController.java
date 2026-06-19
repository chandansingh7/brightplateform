package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.TenantBrandingService;
import com.brightsso.identity.service.UpdateTenantBrandingCommand;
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
@RequestMapping("/portal/branding")
public class PortalBrandingController {

    private final TenantBrandingService tenantBrandingService;
    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalBrandingController(
            TenantBrandingService tenantBrandingService,
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.tenantBrandingService = tenantBrandingService;
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String brandingForm(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.BRANDING_READ);
        portalSupport.populateModel(model, session, "branding");
        model.addAttribute("branding", tenantBrandingService.resolve(tenantId));
        model.addAttribute("loginPreviewUrl", portalSupport.issuer() + "/login");
        return "portal/branding";
    }

    @PostMapping
    public String saveBranding(
            @RequestParam(required = false) String pageTitle,
            @RequestParam(required = false) String logoUrl,
            @RequestParam(required = false) String primaryColor,
            @RequestParam(required = false) String backgroundColor,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.BRANDING_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            tenantBrandingService.save(tenantId, new UpdateTenantBrandingCommand(
                    pageTitle, logoUrl, primaryColor, backgroundColor
            ));
            auditLogService.record(
                    portalAuthorization.auditContext(request, session),
                    AuditAction.TENANT_BRANDING_UPDATED,
                    "tenant",
                    tenantId.toString(),
                    "Tenant login branding updated"
            );
            redirectAttributes.addFlashAttribute("brandingUpdated", true);
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/portal/branding";
    }
}
