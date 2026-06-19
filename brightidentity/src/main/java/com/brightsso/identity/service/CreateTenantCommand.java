package com.brightsso.identity.service;

public record CreateTenantCommand(
        String name,
        String slug
) {
}
