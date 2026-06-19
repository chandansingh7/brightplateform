package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.CreateTenantCommand;
import com.brightsso.identity.service.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/portal/tenants")
@Validated
public class PortalTenantsController {

    private final TenantService tenantService;
    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalTenantsController(
            TenantService tenantService,
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.tenantService = tenantService;
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String tenants(HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.TENANTS_READ);
        portalSupport.populateModel(model, session, "tenants");
        model.addAttribute("tenants", tenantService.listActiveTenants());
        return "portal/tenants";
    }

    @GetMapping("/new")
    public String newTenantForm(HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.TENANTS_WRITE);
        portalSupport.populateModel(model, session, "tenants");
        return "portal/tenant-form";
    }

    @PostMapping
    public String createTenant(
            @RequestParam @NotBlank String name,
            @RequestParam @NotBlank String slug,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.TENANTS_WRITE);
        try {
            Tenant tenant = tenantService.createTenant(new CreateTenantCommand(name, slug));
            auditLogService.record(portalAuthorization.auditContext(request, session),
                    AuditAction.TENANT_CREATED, "tenant", tenant.getId().toString(), "Tenant created via portal");
            redirectAttributes.addFlashAttribute("tenantCreated", true);
            return "redirect:/portal/tenants";
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/tenants/new";
        }
    }
}
