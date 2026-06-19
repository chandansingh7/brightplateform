package com.brightsso.gate.security;

import com.brightsso.gate.config.GateProperties;
import com.brightsso.gate.portal.PortalAuthService;
import com.brightsso.gate.portal.PortalSession;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(2)
public class PortalAuthFilter extends OncePerRequestFilter {

    /** @deprecated use {@link PortalSession#LEGACY_ADMIN_FLAG} */
    @Deprecated
    public static final String ADMIN_SESSION_KEY = PortalSession.LEGACY_ADMIN_FLAG;

    private final GateProperties gateProperties;
    private final PortalAuthService portalAuthService;

    public PortalAuthFilter(GateProperties gateProperties, PortalAuthService portalAuthService) {
        this.gateProperties = gateProperties;
        this.portalAuthService = portalAuthService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/css") || uri.startsWith("/js")) {
            return true;
        }
        return !uri.startsWith("/portal") && !uri.startsWith("/admin");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!gateProperties.isPortalEnabled()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String uri = request.getRequestURI();
        if (isPublicPortalPath(uri)) {
            filterChain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        if (portalAuthService.isAuthenticated(session)) {
            filterChain.doFilter(request, response);
            return;
        }

        String apiKey = request.getHeader("X-Admin-Api-Key");
        if (gateProperties.isAdminApiKeyConfigured()
                && apiKey != null
                && apiKey.equals(gateProperties.getAdminApiKey())) {
            HttpSession bootstrapSession = request.getSession(true);
            portalAuthService.establishBootstrapSession(bootstrapSession);
            filterChain.doFilter(request, response);
            return;
        }

        response.sendRedirect(buildLoginRedirect(uri));
    }

    private static String buildLoginRedirect(String requestedUri) {
        if (requestedUri.startsWith("/admin")) {
            return "/portal/login?returnUrl="
                    + java.net.URLEncoder.encode(requestedUri, java.nio.charset.StandardCharsets.UTF_8);
        }
        return "/portal/login";
    }

    private static boolean isPublicPortalPath(String uri) {
        if (uri.startsWith("/portal/portal.")) {
            return true;
        }
        return "/portal/login".equals(uri)
                || "/admin/login".equals(uri)
                || "/portal/logout".equals(uri);
    }
}
