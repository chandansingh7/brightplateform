package com.brightsso.identity.service;

import java.util.Set;
import java.util.UUID;

public record CreateRoleCommand(
        UUID tenantId,
        String name,
        String description,
        Set<UUID> permissionIds
) {
}
