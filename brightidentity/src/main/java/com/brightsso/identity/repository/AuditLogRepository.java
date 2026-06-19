package com.brightsso.identity.repository;

import com.brightsso.identity.domain.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    List<AuditLog> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    List<AuditLog> findByTenantIdAndCreatedAtAfterOrderByCreatedAtAsc(
            UUID tenantId,
            Instant since,
            Pageable pageable
    );
}
