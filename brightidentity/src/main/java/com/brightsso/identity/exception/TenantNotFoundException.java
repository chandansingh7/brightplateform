package com.brightsso.identity.exception;

import java.util.UUID;

public class TenantNotFoundException extends IdentityException {

    public TenantNotFoundException(UUID tenantId) {
        super("TENANT_NOT_FOUND", "Tenant not found: " + tenantId);
    }

    public TenantNotFoundException(String slug) {
        super("TENANT_NOT_FOUND", "Tenant not found: " + slug);
    }
}
