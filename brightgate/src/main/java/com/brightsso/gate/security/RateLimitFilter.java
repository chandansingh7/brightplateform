package com.brightsso.gate.security;

import com.brightsso.gate.config.GateProperties;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

@Component
@Order(1)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final GateProperties gateProperties;
    private final AuditLogService auditLogService;

    public RateLimitFilter(
            RateLimitService rateLimitService,
            GateProperties gateProperties,
            AuditLogService auditLogService
    ) {
        this.rateLimitService = rateLimitService;
        this.gateProperties = gateProperties;
        this.auditLogService = auditLogService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean loginPath = "/login".equals(path) || "/login/mfa".equals(path);
        boolean tokenPath = "/oauth2/token".equals(path);

        if (!HttpMethod.POST.matches(request.getMethod()) || (!loginPath && !tokenPath)) {
            filterChain.doFilter(request, response);
            return;
        }

        int limit = tokenPath
                ? gateProperties.getTokenRateLimitPerMinute()
                : gateProperties.getLoginRateLimitPerMinute();

        String key = path + ":" + clientIp(request);
        if (!rateLimitService.tryConsume(key, limit, Duration.ofMinutes(1))) {
            auditLogService.record(
                    AuditContext.anonymous(clientIp(request), request.getHeader("User-Agent")),
                    AuditAction.RATE_LIMIT_EXCEEDED,
                    "endpoint",
                    path,
                    "Rate limit exceeded"
            );
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"rate_limit_exceeded\",\"error_description\":\"Too many requests\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
