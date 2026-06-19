package com.brightsso.identity.repository;

import com.brightsso.identity.domain.ScimBearerToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScimBearerTokenRepository extends JpaRepository<ScimBearerToken, UUID> {

    List<ScimBearerToken> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    Optional<ScimBearerToken> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("SELECT token FROM ScimBearerToken token JOIN FETCH token.tenant WHERE token.tokenHash = :tokenHash AND token.active = true")
    Optional<ScimBearerToken> findActiveByTokenHash(@Param("tokenHash") String tokenHash);
}
