package com.brightsso.identity.audit;

import com.brightsso.identity.domain.AuditLog;
import com.brightsso.identity.repository.AuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public AuditLog record(
            AuditContext context,
            String action,
            String resourceType,
            String resourceId,
            String details
    ) {
        AuditLog entry = new AuditLog(
                context.tenantId(),
                context.actorUserId(),
                action,
                resourceType,
                resourceId,
                context.ipAddress(),
                context.userAgent(),
                details
        );
        return auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> listRecentByTenant(UUID tenantId, int limit) {
        return auditLogRepository.findByTenantIdOrderByCreatedAtDesc(
                tenantId,
                PageRequest.of(0, limit)
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLog> exportForTenant(UUID tenantId, Instant since, int limit) {
        PageRequest page = PageRequest.of(0, limit);
        if (since == null) {
            return auditLogRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, page);
        }
        return auditLogRepository.findByTenantIdAndCreatedAtAfterOrderByCreatedAtAsc(tenantId, since, page);
    }
}
