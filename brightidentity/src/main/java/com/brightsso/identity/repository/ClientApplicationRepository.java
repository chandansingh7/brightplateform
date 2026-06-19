package com.brightsso.identity.repository;

import com.brightsso.identity.domain.ClientApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClientApplicationRepository extends JpaRepository<ClientApplication, UUID> {

    Optional<ClientApplication> findByClientId(String clientId);

    boolean existsByClientId(String clientId);

    List<ClientApplication> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    Optional<ClientApplication> findByIdAndTenantId(UUID id, UUID tenantId);
}
