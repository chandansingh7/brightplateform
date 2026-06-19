package com.brightsso.gate.portal;

import java.util.Set;
import java.util.UUID;

public record PortalContext(
        UUID userId,
        String email,
        String displayName,
        UUID homeTenantId,
        UUID selectedTenantId,
        Set<String> permissions,
        boolean bootstrapMode
) {
    public boolean hasPermission(String permission) {
        return bootstrapMode || permissions.contains(permission);
    }

    public UUID effectiveTenantId() {
        return selectedTenantId != null ? selectedTenantId : homeTenantId;
    }
}
