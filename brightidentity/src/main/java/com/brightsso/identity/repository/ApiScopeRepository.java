package com.brightsso.identity.repository;

import com.brightsso.identity.domain.ApiScope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiScopeRepository extends JpaRepository<ApiScope, UUID> {

    List<ApiScope> findAllByTenantIdOrderByScopeNameAsc(UUID tenantId);

    Optional<ApiScope> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<ApiScope> findByTenantIdAndScopeName(UUID tenantId, String scopeName);

    boolean existsByTenantIdAndScopeName(UUID tenantId, String scopeName);
}
