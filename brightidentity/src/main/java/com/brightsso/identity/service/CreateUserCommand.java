package com.brightsso.identity.service;

import java.util.Set;
import java.util.UUID;

public record CreateUserCommand(
        UUID tenantId,
        String email,
        String displayName,
        Set<UUID> roleIds
) {
}
