package com.brightsso.identity.service;

import com.brightsso.identity.domain.Permission;
import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.PermissionNotFoundException;
import com.brightsso.identity.exception.RoleNotFoundException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.PermissionRepository;
import com.brightsso.identity.repository.RoleRepository;
import com.brightsso.identity.repository.TenantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private PermissionRepository permissionRepository;

    @InjectMocks
    private RoleService roleService;

    @Test
    void createRolePersistsWithPermissions() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        UUID tenantId = UUID.randomUUID();
        UUID permissionId = UUID.randomUUID();
        Permission permission = new Permission("users", "read", "Read users");

        when(tenant.getId()).thenReturn(tenantId);
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(roleRepository.existsByTenantIdAndName(tenantId, "admin")).thenReturn(false);
        when(permissionRepository.findById(permissionId)).thenReturn(Optional.of(permission));
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Role created = roleService.createRole(new CreateRoleCommand(
                tenantId,
                " admin ",
                "Tenant administrator",
                Set.of(permissionId)
        ));

        assertEquals("admin", created.getName());
        assertEquals(1, created.getPermissions().size());
    }

    @Test
    void createRoleRejectsDuplicateName() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        UUID tenantId = UUID.randomUUID();
        when(tenant.getId()).thenReturn(tenantId);
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(roleRepository.existsByTenantIdAndName(tenantId, "admin")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> roleService.createRole(
                new CreateRoleCommand(tenantId, "admin", "desc", Set.of())
        ));
        verify(roleRepository, never()).save(any());
    }

    @Test
    void createRoleFailsWhenTenantMissing() {
        UUID tenantId = UUID.randomUUID();
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());

        assertThrows(TenantNotFoundException.class, () -> roleService.createRole(
                new CreateRoleCommand(tenantId, "admin", "desc", Set.of())
        ));
    }

    @Test
    void getRoleByIdThrowsWhenMissing() {
        UUID roleId = UUID.randomUUID();
        when(roleRepository.findByIdWithTenant(roleId)).thenReturn(Optional.empty());

        assertThrows(RoleNotFoundException.class, () -> roleService.getRoleById(roleId));
    }

    @Test
    void grantPermissionsFailsWhenPermissionMissing() {
        UUID roleId = UUID.randomUUID();
        UUID permissionId = UUID.randomUUID();
        Role role = org.mockito.Mockito.mock(Role.class);

        when(roleRepository.findByIdWithTenant(roleId)).thenReturn(Optional.of(role));
        when(permissionRepository.findById(permissionId)).thenReturn(Optional.empty());

        assertThrows(PermissionNotFoundException.class, () -> roleService.grantPermissions(
                roleId,
                Set.of(permissionId)
        ));
    }
}
