package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.portal.PortalPermissions;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PortalAuthorization {

    private final PortalAuthService portalAuthService;

    public PortalAuthorization(PortalAuthService portalAuthService) {
        this.portalAuthService = portalAuthService;
    }

    public PortalContext requireContext(HttpSession session) {
        PortalContext context = portalAuthService.currentContext(session);
        if (context == null) {
            throw new PortalAccessDeniedException(PortalPermissions.ACCESS);
        }
        return context;
    }

    public UUID currentTenantId(HttpSession session) {
        return requireContext(session).effectiveTenantId();
    }

    public void requirePermission(HttpSession session, String permission) {
        PortalContext context = requireContext(session);
        if (!context.hasPermission(permission)) {
            throw new PortalAccessDeniedException(permission);
        }
    }

    public boolean can(HttpSession session, String permission) {
        PortalContext context = portalAuthService.currentContext(session);
        return context != null && context.hasPermission(permission);
    }

    public AuditContext auditContext(HttpServletRequest request, HttpSession session) {
        PortalContext context = portalAuthService.currentContext(session);
        if (context == null) {
            return AuditContext.anonymous(null, request.getHeader("User-Agent"));
        }
        return new AuditContext(
                context.effectiveTenantId(),
                context.userId(),
                clientIp(request),
                request.getHeader("User-Agent")
        );
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
