package com.brightsso.identity.audit;

import java.util.UUID;

public record AuditContext(
        UUID tenantId,
        UUID actorUserId,
        String ipAddress,
        String userAgent
) {

    public static AuditContext anonymous(String ipAddress, String userAgent) {
        return new AuditContext(null, null, ipAddress, userAgent);
    }
}
