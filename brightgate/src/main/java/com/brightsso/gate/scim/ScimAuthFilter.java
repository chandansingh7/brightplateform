package com.brightsso.gate.scim;

import com.brightsso.identity.service.ScimBearerTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Component
@Order(0)
public class ScimAuthFilter extends OncePerRequestFilter {

    private final ScimProperties scimProperties;
    private final ScimBearerTokenService scimBearerTokenService;

    public ScimAuthFilter(ScimProperties scimProperties, ScimBearerTokenService scimBearerTokenService) {
        this.scimProperties = scimProperties;
        this.scimBearerTokenService = scimBearerTokenService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/scim/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!scimProperties.isEnabled()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            writeScimError(response, 401, "invalidCredentials", "Missing bearer token");
            return;
        }

        String token = authorization.substring("Bearer ".length()).trim();
        Optional<UUID> tenantId = resolveTenantId(token);
        if (tenantId.isEmpty()) {
            writeScimError(response, 401, "invalidCredentials", "Invalid bearer token");
            return;
        }

        request.setAttribute(ScimTenantContext.REQUEST_ATTRIBUTE, tenantId.get());
        filterChain.doFilter(request, response);
    }

    private Optional<UUID> resolveTenantId(String token) {
        if (scimProperties.hasGlobalToken() && token.equals(scimProperties.getBearerToken())) {
            return Optional.of(scimProperties.getTenantId());
        }
        return scimBearerTokenService.authenticate(token);
    }

    static void writeScimError(HttpServletResponse response, int status, String scimType, String detail)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/scim+json");
        response.getWriter().write("""
                {"schemas":["urn:ietf:params:scim:api:messages:2.0:Error"],"status":"%d","scimType":"%s","detail":"%s"}
                """.formatted(status, scimType, detail));
    }
}
