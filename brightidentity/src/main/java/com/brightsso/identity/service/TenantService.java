package com.brightsso.identity.service;

import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<Tenant> listActiveTenants() {
        return tenantRepository.findAllByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Tenant getById(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new TenantNotFoundException(tenantId));
    }

    @Transactional(readOnly = true)
    public Tenant getBySlug(String slug) {
        return tenantRepository.findBySlug(normalizeSlug(slug))
                .orElseThrow(() -> new TenantNotFoundException(slug));
    }

    @Transactional
    public Tenant createTenant(CreateTenantCommand command) {
        String slug = normalizeSlug(command.slug());
        if (tenantRepository.findBySlug(slug).isPresent()) {
            throw new DuplicateResourceException("Tenant", slug);
        }

        Tenant tenant = new Tenant(command.name().trim(), slug);
        return tenantRepository.save(tenant);
    }

    public static String normalizeSlug(String slug) {
        return slug.trim().toLowerCase();
    }
}
