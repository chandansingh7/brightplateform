package com.brightsso.identity.service;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.InvalidClientException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.federation.IdentityProviderConfigParser;
import com.brightsso.identity.federation.LdapProviderConfig;
import com.brightsso.identity.federation.OidcProviderConfig;
import com.brightsso.identity.federation.SamlProviderConfig;
import com.brightsso.identity.repository.IdentityProviderRepository;
import com.brightsso.identity.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class IdentityProviderService {

    private final IdentityProviderRepository identityProviderRepository;
    private final TenantRepository tenantRepository;

    public IdentityProviderService(
            IdentityProviderRepository identityProviderRepository,
            TenantRepository tenantRepository
    ) {
        this.identityProviderRepository = identityProviderRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<IdentityProvider> listEnabledByTenant(UUID tenantId) {
        return identityProviderRepository.findAllByTenantIdAndEnabledTrueOrderByDisplayOrderAscNameAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public List<IdentityProvider> listByTenant(UUID tenantId) {
        return identityProviderRepository.findAllByTenantIdOrderByDisplayOrderAscNameAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public IdentityProvider getByIdAndTenant(UUID id, UUID tenantId) {
        return identityProviderRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new InvalidClientException("Identity provider not found"));
    }

    @Transactional(readOnly = true)
    public IdentityProvider getEnabledById(UUID id) {
        IdentityProvider provider = identityProviderRepository.findByIdWithTenant(id)
                .orElseThrow(() -> new InvalidClientException("Identity provider not found"));
        if (!provider.isEnabled()) {
            throw new InvalidClientException("Identity provider is disabled");
        }
        return provider;
    }

    @Transactional
    public IdentityProvider create(CreateIdentityProviderCommand command) {
        Tenant tenant = tenantRepository.findById(command.tenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.tenantId()));
        validateConfig(command.providerType(), command.configJson());

        IdentityProvider provider = new IdentityProvider(
                tenant,
                command.name().trim(),
                command.providerType(),
                command.configJson()
        );
        provider.setDisplayOrder(command.displayOrder());
        provider.setEnabled(command.enabled());
        provider.replaceEmailDomains(normalizeEmailDomains(command.emailDomains()));
        return identityProviderRepository.save(provider);
    }

    @Transactional
    public IdentityProvider update(UUID id, UUID tenantId, UpdateIdentityProviderCommand command) {
        IdentityProvider provider = getByIdAndTenant(id, tenantId);
        validateConfig(provider.getProviderType(), command.configJson());
        provider.setName(command.name().trim());
        provider.setConfigJson(command.configJson());
        provider.setEnabled(command.enabled());
        provider.setDisplayOrder(command.displayOrder());
        provider.replaceEmailDomains(normalizeEmailDomains(command.emailDomains()));
        return identityProviderRepository.save(provider);
    }

    public OidcProviderConfig oidcConfig(IdentityProvider provider) {
        return IdentityProviderConfigParser.parseOidc(provider);
    }

    public SamlProviderConfig samlConfig(IdentityProvider provider) {
        return IdentityProviderConfigParser.parseSaml(provider);
    }

    public LdapProviderConfig ldapConfig(IdentityProvider provider) {
        return IdentityProviderConfigParser.parseLdap(provider);
    }

    private static void validateConfig(IdentityProviderType type, String configJson) {
        if (configJson == null || configJson.isBlank()) {
            throw new InvalidClientException("Provider config is required");
        }
        switch (type) {
            case OIDC -> IdentityProviderConfigParser.parseOidc(
                    new IdentityProvider(null, "validate", IdentityProviderType.OIDC, configJson)
            );
            case SAML -> IdentityProviderConfigParser.parseSaml(
                    new IdentityProvider(null, "validate", IdentityProviderType.SAML, configJson)
            );
            case LDAP -> IdentityProviderConfigParser.parseLdap(
                    new IdentityProvider(null, "validate", IdentityProviderType.LDAP, configJson)
            );
        }
    }

    public static Set<String> normalizeEmailDomains(Set<String> emailDomains) {
        if (emailDomains == null || emailDomains.isEmpty()) {
            return Set.of();
        }
        return emailDomains.stream()
                .map(String::trim)
                .filter(domain -> !domain.isBlank())
                .map(domain -> domain.toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static Set<String> parseEmailDomains(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return normalizeEmailDomains(Arrays.stream(raw.split("[,\\s]+")).collect(Collectors.toSet()));
    }
}
