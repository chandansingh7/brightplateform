package com.brightsso.identity.repository;

import com.brightsso.identity.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    @Query("SELECT r FROM Role r JOIN FETCH r.tenant WHERE r.id = :id")
    Optional<Role> findByIdWithTenant(@Param("id") UUID id);

    Optional<Role> findByTenantIdAndName(UUID tenantId, String name);

    boolean existsByTenantIdAndName(UUID tenantId, String name);

    @Query("""
            SELECT DISTINCT r FROM Role r
            JOIN FETCH r.permissions
            WHERE r.tenant.id = :tenantId
            ORDER BY r.name
            """)
    java.util.List<Role> findAllByTenantIdWithPermissions(@Param("tenantId") UUID tenantId);
}
