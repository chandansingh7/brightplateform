package com.brightsso.gate.portal;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.gate.config.GateProperties;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.RoleRepository;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortalBootstrapRunnerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserService userService;

    @Mock
    private CredentialService credentialService;

    private GateProperties gateProperties;
    private PortalBootstrapRunner runner;

    @BeforeEach
    void setUp() {
        gateProperties = new GateProperties();
        gateProperties.setPortalAdminEmail("admin@localhost");
        gateProperties.setPortalAdminPassword("bootstrap-password");
        runner = new PortalBootstrapRunner(
                gateProperties,
                userRepository,
                roleRepository,
                userService,
                credentialService
        );
    }

    @Test
    void syncsPasswordWhenBootstrapAdminAlreadyExists() throws Exception {
        User existing = org.mockito.Mockito.mock(User.class);
        UUID userId = UUID.randomUUID();
        when(existing.getId()).thenReturn(userId);
        when(existing.isEmailVerified()).thenReturn(true);
        when(userRepository.findByTenantIdAndEmail(DefaultTenant.ID, "admin@localhost"))
                .thenReturn(Optional.of(existing));
        when(credentialService.syncPasswordIfNeeded(userId, "bootstrap-password")).thenReturn(true);

        runner.run(new DefaultApplicationArguments());

        verify(credentialService).syncPasswordIfNeeded(userId, "bootstrap-password");
        verify(userService, never()).createUser(any());
        verify(credentialService, never()).setPassword(any(), any());
    }

    @Test
    void createsBootstrapAdminWhenMissing() throws Exception {
        Role adminRole = org.mockito.Mockito.mock(Role.class);
        UUID roleId = UUID.randomUUID();
        User created = org.mockito.Mockito.mock(User.class);
        UUID userId = UUID.randomUUID();

        when(userRepository.findByTenantIdAndEmail(DefaultTenant.ID, "admin@localhost"))
                .thenReturn(Optional.empty());
        when(roleRepository.findByTenantIdAndName(DefaultTenant.ID, "admin"))
                .thenReturn(Optional.of(adminRole));
        when(adminRole.getId()).thenReturn(roleId);
        when(userService.createUser(any(CreateUserCommand.class))).thenReturn(created);
        when(created.getId()).thenReturn(userId);

        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<CreateUserCommand> commandCaptor = ArgumentCaptor.forClass(CreateUserCommand.class);
        verify(userService).createUser(commandCaptor.capture());
        CreateUserCommand command = commandCaptor.getValue();
        assertFalse(command.email().isBlank());
        assertTrue(command.roleIds().contains(roleId));
        verify(credentialService).setPassword(userId, "bootstrap-password");
        verify(created).markEmailVerified();
        verify(userRepository).save(created);
    }
}
