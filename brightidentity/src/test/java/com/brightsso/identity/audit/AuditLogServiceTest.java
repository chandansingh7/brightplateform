package com.brightsso.identity.audit;

import com.brightsso.identity.domain.AuditLog;
import com.brightsso.identity.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void recordPersistsAuditEntry() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AuditContext context = new AuditContext(tenantId, userId, "127.0.0.1", "JUnit");

        auditLogService.record(context, AuditAction.USER_LOGIN_SUCCESS, "user", userId.toString(), "ok");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertEquals(AuditAction.USER_LOGIN_SUCCESS, captor.getValue().getAction());
    }
}
