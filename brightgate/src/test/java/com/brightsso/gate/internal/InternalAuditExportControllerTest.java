package com.brightsso.gate.internal;

import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.AuditLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternalAuditExportControllerTest {

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private InternalAuditExportController controller;

    @Test
    void exportMapsAuditEntries() {
        UUID tenantId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-06-18T12:00:00Z");
        AuditLog log = org.mockito.Mockito.mock(AuditLog.class);
        when(log.getId()).thenReturn(entryId);
        when(log.getTenantId()).thenReturn(tenantId);
        when(log.getActorUserId()).thenReturn(null);
        when(log.getAction()).thenReturn("PORTAL_LOGIN_SUCCESS");
        when(log.getResourceType()).thenReturn("user");
        when(log.getResourceId()).thenReturn("user-1");
        when(log.getIpAddress()).thenReturn("127.0.0.1");
        when(log.getUserAgent()).thenReturn("curl");
        when(log.getDetails()).thenReturn("Portal login succeeded");
        when(log.getCreatedAt()).thenReturn(createdAt);

        when(auditLogService.exportForTenant(eq(tenantId), isNull(), eq(500))).thenReturn(List.of(log));

        List<InternalAuditExportController.AuditExportEntry> entries =
                controller.export(tenantId, null, 500);

        assertEquals(1, entries.size());
        assertEquals("PORTAL_LOGIN_SUCCESS", entries.get(0).action());
        assertEquals(createdAt, entries.get(0).createdAt());
    }
}
