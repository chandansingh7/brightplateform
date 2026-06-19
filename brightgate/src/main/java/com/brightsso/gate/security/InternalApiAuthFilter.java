package com.brightsso.gate.security;

import com.brightsso.gate.config.GateProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Protects {@code /internal/**} with {@code X-Admin-Api-Key} when configured.
 */
@Component
@Order(0)
public class InternalApiAuthFilter extends OncePerRequestFilter {

    private final GateProperties gateProperties;

    public InternalApiAuthFilter(GateProperties gateProperties) {
        this.gateProperties = gateProperties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!gateProperties.isAdminApiKeyConfigured()) {
            filterChain.doFilter(request, response);
            return;
        }

        String apiKey = request.getHeader("X-Admin-Api-Key");
        if (apiKey != null && apiKey.equals(gateProperties.getAdminApiKey())) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"unauthorized\",\"message\":\"Valid X-Admin-Api-Key required\"}");
    }
}
