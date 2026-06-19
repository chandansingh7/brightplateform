package com.brightsso.identity.service;

import java.util.UUID;

public record CreateGroupCommand(
        UUID tenantId,
        String name,
        String description
) {
}
