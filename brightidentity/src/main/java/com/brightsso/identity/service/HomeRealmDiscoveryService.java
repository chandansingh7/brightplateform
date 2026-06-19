package com.brightsso.identity.service;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.repository.IdentityProviderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class HomeRealmDiscoveryService {

    private final IdentityProviderRepository identityProviderRepository;

    public HomeRealmDiscoveryService(IdentityProviderRepository identityProviderRepository) {
        this.identityProviderRepository = identityProviderRepository;
    }

    @Transactional(readOnly = true)
    public Optional<IdentityProviderHint> resolveProvider(UUID tenantId, String email) {
        String domain = extractEmailDomain(email);
        if (domain == null) {
            return Optional.empty();
        }
        List<IdentityProvider> providers = identityProviderRepository.findEnabledByTenantIdAndEmailDomain(tenantId, domain);
        if (providers.isEmpty()) {
            return Optional.empty();
        }
        IdentityProvider provider = providers.get(0);
        return Optional.of(toHint(provider));
    }

    public static String extractEmailDomain(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            return null;
        }
        String domain = email.substring(email.lastIndexOf('@') + 1).trim().toLowerCase(Locale.ROOT);
        return domain.isBlank() ? null : domain;
    }

    public static IdentityProviderHint toHint(IdentityProvider provider) {
        String loginPath = switch (provider.getProviderType()) {
            case OIDC -> "/login/external/" + provider.getId();
            case SAML -> "/saml2/authenticate/" + provider.getId();
            case LDAP -> null;
        };
        return new IdentityProviderHint(
                provider.getId(),
                provider.getName(),
                provider.getProviderType().name(),
                loginPath
        );
    }

    public record IdentityProviderHint(UUID id, String name, String type, String loginPath) {
    }

    public static Map<String, String> toResponse(IdentityProviderHint hint) {
        return Map.of(
                "id", hint.id().toString(),
                "name", hint.name(),
                "type", hint.type(),
                "loginPath", hint.loginPath() != null ? hint.loginPath() : ""
        );
    }
}
