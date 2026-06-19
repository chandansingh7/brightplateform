package com.brightsso.gate.portal;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.TenantService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class PortalSupport {

    public static final String JWT_SECRET_ENV_VAR = "${BRIGHTPLATEFORM_JWT_SECRET:}";

    private final AuthProperties authProperties;
    private final TenantService tenantService;
    private final PortalAuthorization portalAuthorization;

    public PortalSupport(
            AuthProperties authProperties,
            TenantService tenantService,
            PortalAuthorization portalAuthorization
    ) {
        this.authProperties = authProperties;
        this.tenantService = tenantService;
        this.portalAuthorization = portalAuthorization;
    }

    public void populateModel(Model model, HttpSession session, String activeNav) {
        PortalContext context = portalAuthorization.requireContext(session);
        model.addAttribute("issuer", authProperties.getIssuer().toString());
        model.addAttribute("activeNav", activeNav);
        model.addAttribute("portalContext", context);
        model.addAttribute("canReadApps", context.hasPermission(PortalPermissions.APPLICATIONS_READ));
        model.addAttribute("canWriteApps", context.hasPermission(PortalPermissions.APPLICATIONS_WRITE));
        model.addAttribute("canReadUsers", context.hasPermission(PortalPermissions.USERS_READ));
        model.addAttribute("canWriteUsers", context.hasPermission(PortalPermissions.USERS_WRITE));
        model.addAttribute("canWriteRoles", context.hasPermission(PortalPermissions.ROLES_WRITE));
        model.addAttribute("canReadAudit", context.hasPermission(PortalPermissions.AUDIT_READ));
        model.addAttribute("canReadIdp", context.hasPermission(PortalPermissions.IDENTITY_PROVIDERS_READ));
        model.addAttribute("canWriteIdp", context.hasPermission(PortalPermissions.IDENTITY_PROVIDERS_WRITE));
        model.addAttribute("canReadTenants", context.hasPermission(PortalPermissions.TENANTS_READ));
        model.addAttribute("canWriteTenants", context.hasPermission(PortalPermissions.TENANTS_WRITE));
        model.addAttribute("canReadSessions", context.hasPermission(PortalPermissions.SESSIONS_READ));
        model.addAttribute("canReadGroups", context.hasPermission(PortalPermissions.GROUPS_READ));
        model.addAttribute("canWriteGroups", context.hasPermission(PortalPermissions.GROUPS_WRITE));
        model.addAttribute("canReadScimTokens", context.hasPermission(PortalPermissions.SCIM_TOKENS_READ));
        model.addAttribute("canWriteScimTokens", context.hasPermission(PortalPermissions.SCIM_TOKENS_WRITE));
        model.addAttribute("canReadApiScopes", context.hasPermission(PortalPermissions.API_SCOPES_READ));
        model.addAttribute("canWriteApiScopes", context.hasPermission(PortalPermissions.API_SCOPES_WRITE));
        model.addAttribute("canReadBranding", context.hasPermission(PortalPermissions.BRANDING_READ));
        model.addAttribute("canWriteBranding", context.hasPermission(PortalPermissions.BRANDING_WRITE));
        if (context.hasPermission(PortalPermissions.TENANTS_READ)) {
            model.addAttribute("tenants", tenantService.listActiveTenants());
            Tenant current = tenantService.getById(context.effectiveTenantId());
            model.addAttribute("currentTenant", current);
        }
    }

    public String issuer() {
        return authProperties.getIssuer().toString();
    }

    public static Set<String> parseRedirectUris(String redirectUris) {
        return Arrays.stream(redirectUris.split("\\R"))
                .map(String::trim)
                .filter(uri -> !uri.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static Set<String> resolveScopes(List<String> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return Set.of("openid", "profile");
        }
        Set<String> resolved = scopes.stream()
                .map(scope -> scope.trim().toLowerCase())
                .filter(scope -> !scope.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        resolved.add("openid");
        return resolved;
    }

    public static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public static String loginPath(IdentityProvider provider) {
        return switch (provider.getProviderType()) {
            case OIDC -> "/login/external/" + provider.getId();
            case SAML -> "/saml2/authenticate/" + provider.getId();
            case LDAP -> "Used automatically during password login";
        };
    }
}
