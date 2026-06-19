package com.brightsso.identity.service;

import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.RoleNotFoundException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.RoleRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final RoleRepository roleRepository;

    public UserService(
            UserRepository userRepository,
            TenantRepository tenantRepository,
            RoleRepository roleRepository
    ) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public User createUser(CreateUserCommand command) {
        Tenant tenant = tenantRepository.findById(command.tenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.tenantId()));

        String normalizedEmail = normalizeEmail(command.email());
        if (userRepository.existsByTenantIdAndEmail(tenant.getId(), normalizedEmail)) {
            throw new DuplicateResourceException("User", normalizedEmail);
        }

        User user = new User(tenant, normalizedEmail, command.displayName());
        resolveRoles(tenant.getId(), command.roleIds()).forEach(user::assignRole);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<User> listUsersByTenant(UUID tenantId) {
        return userRepository.findAllByTenantIdWithTenant(tenantId);
    }

    @Transactional(readOnly = true)
    public User getUserById(UUID userId) {
        return userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Transactional(readOnly = true)
    public User getUserByIdWithRoles(UUID userId) {
        return userRepository.findByIdWithTenantAndRoles(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByTenantAndEmail(UUID tenantId, String email) {
        return userRepository.findByTenantIdAndEmail(tenantId, normalizeEmail(email));
    }

    @Transactional
    public User assignRoles(UUID userId, Set<UUID> roleIds) {
        User user = getUserById(userId);
        user.getRoles().clear();
        resolveRoles(user.getTenant().getId(), roleIds).forEach(user::assignRole);
        return userRepository.save(user);
    }

    @Transactional
    public User disableUser(UUID userId) {
        User user = getUserById(userId);
        user.setEnabled(false);
        return userRepository.save(user);
    }

    private Set<Role> resolveRoles(UUID tenantId, Set<UUID> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Set.of();
        }

        Set<Role> roles = new HashSet<>();
        for (UUID roleId : roleIds) {
            Role role = roleRepository.findByIdWithTenant(roleId)
                    .orElseThrow(() -> new RoleNotFoundException(roleId));
            if (!role.getTenant().getId().equals(tenantId)) {
                throw new RoleNotFoundException(roleId);
            }
            roles.add(role);
        }
        return roles;
    }

    @Transactional(readOnly = true)
    public Optional<User> findByTenantAndExternalId(UUID tenantId, String externalId) {
        if (externalId == null || externalId.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByTenantIdAndExternalId(tenantId, externalId.trim());
    }

    @Transactional
    public User updateUserProfile(UUID userId, String displayName, String externalId, Boolean enabled) {
        User user = getUserById(userId);
        if (displayName != null && !displayName.isBlank()) {
            user.setDisplayName(displayName.trim());
        }
        if (externalId != null) {
            user.setExternalId(externalId.isBlank() ? null : externalId.trim());
        }
        if (enabled != null) {
            user.setEnabled(enabled);
        }
        return userRepository.save(user);
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
