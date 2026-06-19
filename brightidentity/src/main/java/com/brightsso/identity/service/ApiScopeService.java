package com.brightsso.identity.service;

import com.brightsso.identity.domain.ApiScope;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.InvalidClientException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.ApiScopeRepository;
import com.brightsso.identity.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ApiScopeService {

    public static final Set<String> STANDARD_SCOPES = Set.of("openid", "profile", "email");

    private static final Pattern CUSTOM_SCOPE_PATTERN = Pattern.compile("^[a-z][a-z0-9_]*(?::[a-z][a-z0-9_]*)+$");

    private final ApiScopeRepository apiScopeRepository;
    private final TenantRepository tenantRepository;

    public ApiScopeService(ApiScopeRepository apiScopeRepository, TenantRepository tenantRepository) {
        this.apiScopeRepository = apiScopeRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<ApiScope> listByTenant(UUID tenantId) {
        return apiScopeRepository.findAllByTenantIdOrderByScopeNameAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public ApiScope getByIdAndTenant(UUID id, UUID tenantId) {
        return apiScopeRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new InvalidClientException("API scope not found"));
    }

    @Transactional(readOnly = true)
    public Set<String> allowedScopesForTenant(UUID tenantId) {
        Set<String> allowed = new LinkedHashSet<>(STANDARD_SCOPES);
        apiScopeRepository.findAllByTenantIdOrderByScopeNameAsc(tenantId)
                .forEach(scope -> allowed.add(scope.getScopeName()));
        return allowed;
    }

    @Transactional(readOnly = true)
    public boolean isScopeAllowedForTenant(UUID tenantId, String scope) {
        if (STANDARD_SCOPES.contains(scope)) {
            return true;
        }
        return apiScopeRepository.findByTenantIdAndScopeName(tenantId, scope).isPresent();
    }

    @Transactional
    public ApiScope create(UUID tenantId, String scopeName, String description) {
        String normalized = normalizeCustomScope(scopeName);
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new TenantNotFoundException(tenantId));
        if (apiScopeRepository.existsByTenantIdAndScopeName(tenantId, normalized)) {
            throw new DuplicateResourceException("scope", normalized);
        }
        return apiScopeRepository.save(new ApiScope(tenant, normalized, blankToNull(description)));
    }

    @Transactional
    public void delete(UUID id, UUID tenantId) {
        ApiScope scope = getByIdAndTenant(id, tenantId);
        apiScopeRepository.delete(scope);
    }

    public static String normalizeCustomScope(String scopeName) {
        if (scopeName == null || scopeName.isBlank()) {
            throw new InvalidClientException("Scope name is required");
        }
        String normalized = scopeName.trim().toLowerCase(Locale.ROOT);
        if (STANDARD_SCOPES.contains(normalized)) {
            throw new InvalidClientException("Cannot register standard OIDC scope: " + normalized);
        }
        if (!CUSTOM_SCOPE_PATTERN.matcher(normalized).matches()) {
            throw new InvalidClientException(
                    "Custom scope must match pattern resource:action (e.g. orders:read): " + normalized
            );
        }
        return normalized;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
