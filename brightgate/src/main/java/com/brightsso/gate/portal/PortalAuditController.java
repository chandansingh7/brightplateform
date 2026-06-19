package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.portal.PortalPermissions;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

@Controller
@RequestMapping("/portal/audit")
public class PortalAuditController {

    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalAuditController(
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String auditLogs(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.AUDIT_READ);
        portalSupport.populateModel(model, session, "audit");
        model.addAttribute("auditLogs", auditLogService.listRecentByTenant(tenantId, 50));
        return "portal/audit";
    }
}
