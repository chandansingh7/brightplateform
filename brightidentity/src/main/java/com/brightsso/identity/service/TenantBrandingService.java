package com.brightsso.identity.service;

import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.TenantBranding;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.TenantBrandingRepository;
import com.brightsso.identity.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TenantBrandingService {

    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private final TenantBrandingRepository tenantBrandingRepository;
    private final TenantRepository tenantRepository;

    public TenantBrandingService(
            TenantBrandingRepository tenantBrandingRepository,
            TenantRepository tenantRepository
    ) {
        this.tenantBrandingRepository = tenantBrandingRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public TenantBrandingView resolve(UUID tenantId) {
        return tenantBrandingRepository.findById(tenantId)
                .map(TenantBrandingView::from)
                .orElse(TenantBrandingView.defaults());
    }

    @Transactional(readOnly = true)
    public TenantBranding getBranding(UUID tenantId) {
        return tenantBrandingRepository.findById(tenantId).orElse(null);
    }

    @Transactional
    public TenantBranding save(UUID tenantId, UpdateTenantBrandingCommand command) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new TenantNotFoundException(tenantId));
        TenantBranding branding = tenantBrandingRepository.findById(tenantId)
                .orElseGet(() -> new TenantBranding(tenant));
        branding.setPageTitle(blankToNull(command.pageTitle()));
        branding.setLogoUrl(blankToNull(command.logoUrl()));
        branding.setPrimaryColor(normalizeColor(command.primaryColor(), "#1f4fff"));
        branding.setBackgroundColor(normalizeColor(command.backgroundColor(), "#f5f7fb"));
        return tenantBrandingRepository.save(branding);
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String normalizeColor(String color, String defaultColor) {
        if (color == null || color.isBlank()) {
            return defaultColor;
        }
        String normalized = color.trim();
        if (!HEX_COLOR.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Color must be a hex value like #1f4fff");
        }
        return normalized.toLowerCase();
    }
}
