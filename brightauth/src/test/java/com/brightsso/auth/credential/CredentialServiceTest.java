package com.brightsso.auth.credential;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.AccountDisabledException;
import com.brightsso.auth.exception.AccountLockedException;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.password.PasswordService;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CredentialServiceTest {

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordService passwordService;

    private AuthProperties properties;

    @InjectMocks
    private CredentialService credentialService;

    @BeforeEach
    void setUp() {
        properties = new AuthProperties();
        properties.setMaxFailedLoginAttempts(3);
        credentialService = new CredentialService(userRepository, passwordService, properties);
    }

    @Test
    void authenticateReturnsUserForValidCredentials() {
        User user = activeUser();
        user.setPasswordHash("hashed-password");
        when(userRepository.findByTenantIdAndEmail(TENANT_ID, "user@example.com")).thenReturn(Optional.of(user));
        when(passwordService.matches("correct-password", "hashed-password")).thenReturn(true);

        User authenticated = credentialService.authenticate(TENANT_ID, "User@Example.COM", "correct-password");

        assertEquals(user, authenticated);
        verify(userRepository, never()).save(any());
    }

    @Test
    void authenticateRejectsUnknownUser() {
        when(userRepository.findByTenantIdAndEmail(TENANT_ID, "user@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () ->
                credentialService.authenticate(TENANT_ID, "user@example.com", "password"));
    }

    @Test
    void authenticateRejectsDisabledAccount() {
        User user = activeUser();
        user.setEnabled(false);
        user.setPasswordHash("hashed-password");
        when(userRepository.findByTenantIdAndEmail(TENANT_ID, "user@example.com")).thenReturn(Optional.of(user));

        assertThrows(AccountDisabledException.class, () ->
                credentialService.authenticate(TENANT_ID, "user@example.com", "password"));
    }

    @Test
    void authenticateRejectsLockedAccount() {
        User user = activeUser();
        user.lock();
        user.setPasswordHash("hashed-password");
        when(userRepository.findByTenantIdAndEmail(TENANT_ID, "user@example.com")).thenReturn(Optional.of(user));

        assertThrows(AccountLockedException.class, () ->
                credentialService.authenticate(TENANT_ID, "user@example.com", "password"));
    }

    @Test
    void authenticateLocksAccountAfterTooManyFailures() {
        User user = activeUser();
        user.setPasswordHash("hashed-password");
        ReflectionTestUtils.setField(user, "failedLoginAttempts", 2);
        when(userRepository.findByTenantIdAndEmail(TENANT_ID, "user@example.com")).thenReturn(Optional.of(user));
        when(passwordService.matches("wrong-password", "hashed-password")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () ->
                credentialService.authenticate(TENANT_ID, "user@example.com", "wrong-password"));

        assertTrue(user.isLocked());
    }

    @Test
    void setPasswordHashesAndPersistsUser() {
        User user = activeUser();
        when(userRepository.findByIdWithTenant(USER_ID)).thenReturn(Optional.of(user));
        when(passwordService.hash("new-password")).thenReturn("new-hash");
        when(userRepository.save(user)).thenReturn(user);

        User updated = credentialService.setPassword(USER_ID, "new-password");

        assertEquals("new-hash", updated.getPasswordHash());
        verify(userRepository).save(user);
    }

    @Test
    void setPasswordRejectsUnknownUser() {
        when(userRepository.findByIdWithTenant(USER_ID)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> credentialService.setPassword(USER_ID, "password"));
    }

    @Test
    void syncPasswordIfNeededSkipsMatchingPassword() {
        User user = activeUser();
        user.setPasswordHash("hashed-password");
        when(userRepository.findByIdWithTenant(USER_ID)).thenReturn(Optional.of(user));
        when(passwordService.matches("same-password", "hashed-password")).thenReturn(true);

        assertFalse(credentialService.syncPasswordIfNeeded(USER_ID, "same-password"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void syncPasswordIfNeededUpdatesMismatchedPasswordAndUnlocksAccount() {
        User user = activeUser();
        user.lock();
        user.setPasswordHash("old-hash");
        when(userRepository.findByIdWithTenant(USER_ID)).thenReturn(Optional.of(user));
        when(passwordService.matches("new-password", "old-hash")).thenReturn(false);
        when(passwordService.hash("new-password")).thenReturn("new-hash");
        when(userRepository.save(user)).thenReturn(user);

        assertTrue(credentialService.syncPasswordIfNeeded(USER_ID, "new-password"));

        assertEquals("new-hash", user.getPasswordHash());
        assertFalse(user.isLocked());
        verify(userRepository).save(user);
    }

    private User activeUser() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        User user = new User(tenant, "user@example.com", "Jane Doe");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }
}
