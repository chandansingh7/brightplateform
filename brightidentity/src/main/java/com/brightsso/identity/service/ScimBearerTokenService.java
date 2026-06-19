package com.brightsso.identity.service;

import com.brightsso.identity.domain.ScimBearerToken;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.InvalidClientException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.ScimBearerTokenRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.security.SecureTokenHasher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ScimBearerTokenService {

    public record IssuedScimToken(ScimBearerToken token, String plainTextToken) {
    }

    private final ScimBearerTokenRepository scimBearerTokenRepository;
    private final TenantRepository tenantRepository;

    public ScimBearerTokenService(
            ScimBearerTokenRepository scimBearerTokenRepository,
            TenantRepository tenantRepository
    ) {
        this.scimBearerTokenRepository = scimBearerTokenRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<ScimBearerToken> listByTenant(UUID tenantId) {
        return scimBearerTokenRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    @Transactional
    public IssuedScimToken issue(UUID tenantId, String name) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new TenantNotFoundException(tenantId));
        String plainToken = SecureTokenHasher.generateToken();
        ScimBearerToken token = new ScimBearerToken(
                tenant,
                requireName(name),
                SecureTokenHasher.hash(plainToken)
        );
        return new IssuedScimToken(scimBearerTokenRepository.save(token), plainToken);
    }

    @Transactional
    public void revoke(UUID id, UUID tenantId) {
        ScimBearerToken token = scimBearerTokenRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new InvalidClientException("SCIM token not found"));
        token.deactivate();
        scimBearerTokenRepository.save(token);
    }

    @Transactional
    public Optional<UUID> authenticate(String plainToken) {
        if (plainToken == null || plainToken.isBlank()) {
            return Optional.empty();
        }
        return scimBearerTokenRepository.findActiveByTokenHash(SecureTokenHasher.hash(plainToken))
                .map(token -> {
                    token.recordUse(Instant.now());
                    scimBearerTokenRepository.save(token);
                    return token.getTenant().getId();
                });
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidClientException("Token name is required");
        }
        return name.trim();
    }
}
