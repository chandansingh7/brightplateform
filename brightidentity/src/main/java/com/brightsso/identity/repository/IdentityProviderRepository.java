package com.brightsso.identity.repository;

import com.brightsso.identity.domain.IdentityProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface IdentityProviderRepository extends JpaRepository<IdentityProvider, UUID> {

    @Query("SELECT provider FROM IdentityProvider provider JOIN FETCH provider.tenant WHERE provider.tenant.id = :tenantId AND provider.enabled = true ORDER BY provider.displayOrder ASC, provider.name ASC")
    List<IdentityProvider> findAllByTenantIdAndEnabledTrueOrderByDisplayOrderAscNameAsc(@Param("tenantId") UUID tenantId);

    @Query("SELECT provider FROM IdentityProvider provider JOIN FETCH provider.tenant WHERE provider.tenant.id = :tenantId ORDER BY provider.displayOrder ASC, provider.name ASC")
    List<IdentityProvider> findAllByTenantIdOrderByDisplayOrderAscNameAsc(@Param("tenantId") UUID tenantId);

    @Query("SELECT provider FROM IdentityProvider provider JOIN FETCH provider.tenant WHERE provider.id = :id AND provider.tenant.id = :tenantId")
    java.util.Optional<IdentityProvider> findByIdAndTenantId(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @Query("SELECT provider FROM IdentityProvider provider JOIN FETCH provider.tenant WHERE provider.id = :id")
    java.util.Optional<IdentityProvider> findByIdWithTenant(@Param("id") UUID id);

    @Query("""
            SELECT DISTINCT provider FROM IdentityProvider provider
            JOIN FETCH provider.tenant
            JOIN provider.emailDomains domain
            WHERE provider.tenant.id = :tenantId
              AND provider.enabled = true
              AND domain = :domain
            ORDER BY provider.displayOrder ASC, provider.name ASC
            """)
    List<IdentityProvider> findEnabledByTenantIdAndEmailDomain(
            @Param("tenantId") UUID tenantId,
            @Param("domain") String domain
    );
}
