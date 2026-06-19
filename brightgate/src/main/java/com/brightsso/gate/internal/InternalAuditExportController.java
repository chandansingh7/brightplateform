package com.brightsso.gate.internal;

import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/audit")
@Tag(name = "Internal / Ops", description = "Operational APIs — restrict by network policy in production")
@SecurityRequirement(name = "adminApiKey")
public class InternalAuditExportController {

    private final AuditLogService auditLogService;

    public InternalAuditExportController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    /**
     * SIEM-friendly JSON export. Requires {@code X-Admin-Api-Key} when configured.
     */
    @GetMapping(value = "/export", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Export audit log for SIEM", description = "Poll incrementally with the `since` query parameter (ISO-8601).")
    public List<AuditExportEntry> export(
            @RequestParam UUID tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(defaultValue = "500") int limit
    ) {
        int cappedLimit = Math.min(Math.max(limit, 1), 5000);
        return auditLogService.exportForTenant(tenantId, since, cappedLimit).stream()
                .map(AuditExportEntry::from)
                .toList();
    }

    public record AuditExportEntry(
            UUID id,
            UUID tenantId,
            UUID actorUserId,
            String action,
            String resourceType,
            String resourceId,
            String ipAddress,
            String userAgent,
            String details,
            Instant createdAt
    ) {
        static AuditExportEntry from(AuditLog log) {
            return new AuditExportEntry(
                    log.getId(),
                    log.getTenantId(),
                    log.getActorUserId(),
                    log.getAction(),
                    log.getResourceType(),
                    log.getResourceId(),
                    log.getIpAddress(),
                    log.getUserAgent(),
                    log.getDetails(),
                    log.getCreatedAt()
            );
        }
    }
}
