package com.brightsso.identity.repository;

import com.brightsso.identity.domain.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GroupRepository extends JpaRepository<Group, UUID> {

    @Query("SELECT g FROM Group g JOIN FETCH g.tenant WHERE g.id = :id")
    Optional<Group> findByIdWithTenant(@Param("id") UUID id);

    @Query("""
            SELECT DISTINCT g FROM Group g
            JOIN FETCH g.tenant
            LEFT JOIN FETCH g.members
            WHERE g.id = :id AND g.tenant.id = :tenantId
            """)
    Optional<Group> findByIdAndTenantIdWithMembers(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @Query("""
            SELECT DISTINCT g FROM Group g
            JOIN FETCH g.tenant
            LEFT JOIN FETCH g.members
            WHERE g.tenant.id = :tenantId
            ORDER BY g.name
            """)
    List<Group> findAllByTenantIdWithTenant(@Param("tenantId") UUID tenantId);

    Optional<Group> findByTenantIdAndName(UUID tenantId, String name);

    boolean existsByTenantIdAndName(UUID tenantId, String name);
}
