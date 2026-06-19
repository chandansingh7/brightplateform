package com.brightsso.identity.service;

public record UpdateTenantBrandingCommand(
        String pageTitle,
        String logoUrl,
        String primaryColor,
        String backgroundColor
) {
}
