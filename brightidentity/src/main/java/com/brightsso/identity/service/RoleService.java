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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class RoleService {

    private final RoleRepository roleRepository;
    private final TenantRepository tenantRepository;
    private final PermissionRepository permissionRepository;

    public RoleService(
            RoleRepository roleRepository,
            TenantRepository tenantRepository,
            PermissionRepository permissionRepository
    ) {
        this.roleRepository = roleRepository;
        this.tenantRepository = tenantRepository;
        this.permissionRepository = permissionRepository;
    }

    @Transactional
    public Role createRole(CreateRoleCommand command) {
        Tenant tenant = tenantRepository.findById(command.tenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.tenantId()));

        String roleName = command.name().trim();
        if (roleRepository.existsByTenantIdAndName(tenant.getId(), roleName)) {
            throw new DuplicateResourceException("Role", roleName);
        }

        Role role = new Role(tenant, roleName, command.description());
        resolvePermissions(command.permissionIds()).forEach(role::grantPermission);
        return roleRepository.save(role);
    }

    @Transactional(readOnly = true)
    public Role getRoleById(UUID roleId) {
        return roleRepository.findByIdWithTenant(roleId)
                .orElseThrow(() -> new RoleNotFoundException(roleId));
    }

    @Transactional(readOnly = true)
    public java.util.List<Role> listRolesByTenant(UUID tenantId) {
        return roleRepository.findAllByTenantIdWithPermissions(tenantId);
    }

    @Transactional
    public Role grantPermissions(UUID roleId, Set<UUID> permissionIds) {
        Role role = getRoleById(roleId);
        resolvePermissions(permissionIds).forEach(role::grantPermission);
        return roleRepository.save(role);
    }

    private Set<Permission> resolvePermissions(Set<UUID> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return Set.of();
        }

        Set<Permission> permissions = new HashSet<>();
        for (UUID permissionId : permissionIds) {
            Permission permission = permissionRepository.findById(permissionId)
                    .orElseThrow(() -> new PermissionNotFoundException(permissionId));
            permissions.add(permission);
        }
        return permissions;
    }
}
