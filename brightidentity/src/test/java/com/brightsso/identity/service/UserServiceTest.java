package com.brightsso.identity.service;

import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.RoleRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.repository.UserRepository;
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
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserPersistsNormalizedEmail() {
        Tenant activeTenant = org.mockito.Mockito.mock(Tenant.class);
        UUID resolvedTenantId = UUID.randomUUID();
        when(activeTenant.getId()).thenReturn(resolvedTenantId);
        when(tenantRepository.findById(resolvedTenantId)).thenReturn(Optional.of(activeTenant));
        when(userRepository.existsByTenantIdAndEmail(resolvedTenantId, "user@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateUserCommand command = new CreateUserCommand(
                resolvedTenantId,
                "  User@Example.COM ",
                "Jane Doe",
                Set.of()
        );

        User created = userService.createUser(command);

        assertEquals("user@example.com", created.getEmail());
        verify(userRepository).save(created);
    }

    @Test
    void createUserRejectsDuplicateEmail() {
        Tenant activeTenant = org.mockito.Mockito.mock(Tenant.class);
        UUID resolvedTenantId = UUID.randomUUID();
        when(activeTenant.getId()).thenReturn(resolvedTenantId);
        when(tenantRepository.findById(resolvedTenantId)).thenReturn(Optional.of(activeTenant));
        when(userRepository.existsByTenantIdAndEmail(resolvedTenantId, "user@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.createUser(
                new CreateUserCommand(resolvedTenantId, "user@example.com", "Jane", Set.of())
        ));
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUserFailsWhenTenantMissing() {
        UUID missingTenantId = UUID.randomUUID();
        when(tenantRepository.findById(missingTenantId)).thenReturn(Optional.empty());

        assertThrows(TenantNotFoundException.class, () -> userService.createUser(
                new CreateUserCommand(missingTenantId, "user@example.com", "Jane", Set.of())
        ));
    }

    @Test
    void getUserByIdThrowsWhenMissing() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findByIdWithTenant(userId)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUserById(userId));
    }

    @Test
    void getUserByIdWithRolesLoadsUserFromRepository() {
        UUID userId = UUID.randomUUID();
        User user = org.mockito.Mockito.mock(User.class);
        when(userRepository.findByIdWithTenantAndRoles(userId)).thenReturn(Optional.of(user));

        assertEquals(user, userService.getUserByIdWithRoles(userId));
    }

    @Test
    void getUserByIdWithRolesThrowsWhenMissing() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findByIdWithTenantAndRoles(userId)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUserByIdWithRoles(userId));
    }

    @Test
    void normalizeEmailTrimsAndLowercases() {
        assertEquals("a@b.com", UserService.normalizeEmail("  A@B.COM "));
    }
}
