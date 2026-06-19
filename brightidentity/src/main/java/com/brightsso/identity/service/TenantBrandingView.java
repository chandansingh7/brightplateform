package com.brightsso.identity.service;

import com.brightsso.identity.domain.TenantBranding;

public record TenantBrandingView(
        String pageTitle,
        String logoUrl,
        String primaryColor,
        String backgroundColor
) {

    public static TenantBrandingView defaults() {
        return new TenantBrandingView("Sign in to BrightGate", null, "#1f4fff", "#f5f7fb");
    }

    public static TenantBrandingView from(TenantBranding branding) {
        TenantBrandingView defaults = defaults();
        return new TenantBrandingView(
                branding.getPageTitle() != null ? branding.getPageTitle() : defaults.pageTitle(),
                branding.getLogoUrl(),
                branding.getPrimaryColor() != null ? branding.getPrimaryColor() : defaults.primaryColor(),
                branding.getBackgroundColor() != null ? branding.getBackgroundColor() : defaults.backgroundColor()
        );
    }
}
