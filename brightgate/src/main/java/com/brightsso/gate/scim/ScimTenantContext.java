package com.brightsso.gate.scim;

import java.util.UUID;

public final class ScimTenantContext {

    public static final String REQUEST_ATTRIBUTE = "brightgate.scim.tenantId";

    private ScimTenantContext() {
    }

    public static UUID requireTenantId(jakarta.servlet.http.HttpServletRequest request) {
        Object value = request.getAttribute(REQUEST_ATTRIBUTE);
        if (value instanceof UUID tenantId) {
            return tenantId;
        }
        throw new IllegalStateException("SCIM tenant context is missing");
    }
}
