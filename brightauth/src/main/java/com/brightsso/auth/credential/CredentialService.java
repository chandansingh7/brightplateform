package com.brightsso.auth.credential;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.AccountDisabledException;
import com.brightsso.auth.exception.AccountLockedException;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.password.PasswordService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CredentialService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final AuthProperties properties;

    public CredentialService(
            UserRepository userRepository,
            PasswordService passwordService,
            AuthProperties properties
    ) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.properties = properties;
    }

    @Transactional
    public User authenticate(UUID tenantId, String email, String password) {
        String normalizedEmail = UserService.normalizeEmail(email);
        User user = userRepository.findByTenantIdAndEmail(tenantId, normalizedEmail)
                .orElseThrow(InvalidCredentialsException::new);

        assertAccountActive(user);

        if (!passwordService.matches(password, user.getPasswordHash())) {
            user.recordFailedLogin();
            if (user.getFailedLoginAttempts() >= properties.getMaxFailedLoginAttempts()) {
                user.lock();
            }
            throw new InvalidCredentialsException();
        }

        user.unlock();
        return user;
    }

    @Transactional
    public User setPassword(UUID userId, String rawPassword) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        user.setPasswordHash(passwordService.hash(rawPassword));
        return userRepository.save(user);
    }

    /**
     * Updates the stored password when it differs from {@code rawPassword}, and unlocks the account.
     * Used for bootstrap admin sync from configured env credentials.
     */
    @Transactional
    public boolean syncPasswordIfNeeded(UUID userId, String rawPassword) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        if (user.getPasswordHash() != null && passwordService.matches(rawPassword, user.getPasswordHash())) {
            return false;
        }
        user.setPasswordHash(passwordService.hash(rawPassword));
        user.unlock();
        userRepository.save(user);
        return true;
    }

    private static void assertAccountActive(User user) {
        if (!user.isEnabled()) {
            throw new AccountDisabledException(user.getId());
        }
        if (user.isLocked()) {
            throw new AccountLockedException(user.getId());
        }
        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new InvalidCredentialsException();
        }
    }
}
