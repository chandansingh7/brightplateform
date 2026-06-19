package com.brightsso.identity.repository;

import com.brightsso.identity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("SELECT u FROM User u JOIN FETCH u.tenant WHERE u.id = :id")
    Optional<User> findByIdWithTenant(@Param("id") UUID id);

    @Query("SELECT u FROM User u JOIN FETCH u.tenant WHERE u.tenant.id = :tenantId ORDER BY u.email")
    List<User> findAllByTenantIdWithTenant(@Param("tenantId") UUID tenantId);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.tenant
            LEFT JOIN FETCH u.roles roles
            LEFT JOIN FETCH roles.permissions
            WHERE u.id = :id
            """)
    Optional<User> findByIdWithTenantAndRoles(@Param("id") UUID id);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.tenant
            LEFT JOIN FETCH u.roles
            LEFT JOIN FETCH u.groups
            WHERE u.id = :id
            """)
    Optional<User> findByIdWithTenantRolesAndGroups(@Param("id") UUID id);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.tenant
            LEFT JOIN FETCH u.roles
            LEFT JOIN FETCH u.groups
            WHERE u.tenant.id = :tenantId
            ORDER BY u.email
            """)
    List<User> findAllByTenantIdWithGroups(@Param("tenantId") UUID tenantId);

    Optional<User> findByTenantIdAndExternalId(UUID tenantId, String externalId);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.tenant
            LEFT JOIN FETCH u.roles roles
            LEFT JOIN FETCH roles.permissions
            WHERE u.tenant.id = :tenantId AND u.email = :email
            """)
    Optional<User> findByTenantIdAndEmailWithRoles(
            @Param("tenantId") UUID tenantId,
            @Param("email") String email
    );

    Optional<User> findByTenantIdAndEmail(UUID tenantId, String email);

    boolean existsByTenantIdAndEmail(UUID tenantId, String email);
}
