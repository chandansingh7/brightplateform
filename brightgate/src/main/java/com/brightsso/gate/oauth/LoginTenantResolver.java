package com.brightsso.gate.oauth;

import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.service.ClientApplicationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class LoginTenantResolver {

    private final ClientApplicationService clientApplicationService;

    public LoginTenantResolver(ClientApplicationService clientApplicationService) {
        this.clientApplicationService = clientApplicationService;
    }

    public void bindTenantFromAuthorizeQuery(HttpSession session, String authorizeQuery) {
        UUID tenantId = resolveTenantFromAuthorizeQuery(authorizeQuery);
        session.setAttribute(LoginSession.TENANT_ID, tenantId.toString());
    }

    public UUID resolveLoginTenant(HttpSession session) {
        Object value = session.getAttribute(LoginSession.TENANT_ID);
        if (value instanceof String tenantId && !tenantId.isBlank()) {
            return UUID.fromString(tenantId);
        }
        return DefaultTenant.ID;
    }

    private UUID resolveTenantFromAuthorizeQuery(String authorizeQuery) {
        if (authorizeQuery == null || authorizeQuery.isBlank()) {
            return DefaultTenant.ID;
        }

        for (String part : authorizeQuery.split("&")) {
            if (part.startsWith("client_id=")) {
                String encodedClientId = part.substring("client_id=".length());
                String clientId = URLDecoder.decode(encodedClientId, StandardCharsets.UTF_8);
                ClientApplication client = clientApplicationService.requireEnabledClient(clientId);
                return client.getTenant().getId();
            }
        }
        return DefaultTenant.ID;
    }
}
