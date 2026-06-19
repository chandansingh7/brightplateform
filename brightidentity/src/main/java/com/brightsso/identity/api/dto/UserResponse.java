package com.brightsso.identity.api.dto;

import com.brightsso.identity.domain.User;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record UserResponse(
        UUID id,
        UUID tenantId,
        String email,
        String displayName,
        boolean enabled,
        boolean locked,
        boolean emailVerified,
        Set<String> roles,
        Instant createdAt,
        Instant updatedAt
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getTenant().getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.isEnabled(),
                user.isLocked(),
                user.isEmailVerified(),
                user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toSet()),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
