package com.brightsso.gate.scim;

import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScimUserServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private UserService userService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ScimMapper scimMapper;

    @Mock
    private ScimTenantResolver scimTenantResolver;

    private ScimUserService scimUserService;

    @BeforeEach
    void setUp() {
        when(scimTenantResolver.currentTenantId()).thenReturn(TENANT_ID);
        scimUserService = new ScimUserService(scimTenantResolver, userService, auditLogService, scimMapper);
    }

    @Test
    void createUserReturnsScimResource() {
        Tenant tenant = new Tenant("Default", "default");
        User user = new User(tenant, "dev@example.com", "Developer");
        ReflectionTestUtils.setField(user, "id", UUID.fromString("44444444-4444-4444-4444-444444444444"));
        ScimUserResource request = new ScimUserResource(
                List.of("urn:ietf:params:scim:schemas:core:2.0:User"),
                null,
                "ext-1",
                "dev@example.com",
                "Developer",
                null,
                null,
                true,
                null
        );
        ScimUserResource response = new ScimUserResource(
                List.of("urn:ietf:params:scim:schemas:core:2.0:User"),
                user.getId().toString(),
                "ext-1",
                "dev@example.com",
                "Developer",
                null,
                null,
                true,
                null
        );

        when(userService.createUser(any(CreateUserCommand.class))).thenReturn(user);
        when(userService.updateUserProfile(eq(user.getId()), eq("Developer"), eq("ext-1"), eq(true))).thenReturn(user);
        when(scimMapper.toUserResource(user, "/scim/v2")).thenReturn(response);

        ScimUserResource created = scimUserService.createUser(request);

        assertEquals("dev@example.com", created.userName());
        verify(auditLogService).record(any(), eq(com.brightsso.identity.audit.AuditAction.SCIM_USER_CREATED),
                eq("user"), eq(user.getId().toString()), eq("SCIM user created"));
    }

    @Test
    void createUserMapsDuplicateToScimConflict() {
        when(userService.createUser(any(CreateUserCommand.class)))
                .thenThrow(new DuplicateResourceException("User", "dev@example.com"));

        ScimUserResource request = new ScimUserResource(
                List.of("urn:ietf:params:scim:schemas:core:2.0:User"),
                null,
                null,
                "dev@example.com",
                null,
                null,
                null,
                null,
                null
        );

        assertThrows(ScimConflictException.class, () -> scimUserService.createUser(request));
    }

    @Test
    void createUserRequiresUserName() {
        ScimUserResource request = new ScimUserResource(
                List.of("urn:ietf:params:scim:schemas:core:2.0:User"),
                null,
                null,
                " ",
                null,
                null,
                null,
                null,
                null
        );

        assertThrows(ScimBadRequestException.class, () -> scimUserService.createUser(request));
    }
}
