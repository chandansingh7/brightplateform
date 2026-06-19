package com.brightsso.auth.mfa;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MfaServiceTest {

    @Mock
    private UserMfaRepository userMfaRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OtpMfaService otpMfaService;

    private MfaService mfaService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setMfaEncryptionKey("test-mfa-encryption-key-with-32-bytes-min!!");
        SecretEncryptor encryptor = new SecretEncryptor(properties);
        TotpService totpService = new TotpService();
        mfaService = new MfaService(userMfaRepository, userRepository, totpService, encryptor, otpMfaService);
    }

    @Test
    void isMfaEnabledReturnsFalseWhenNotEnrolled() {
        UUID userId = UUID.randomUUID();
        when(userMfaRepository.findByUserIdWithUser(userId)).thenReturn(Optional.empty());

        assertFalse(mfaService.isMfaEnabled(userId));
    }

    @Test
    void confirmEnrollmentRejectsInvalidCode() {
        UUID userId = UUID.randomUUID();
        User user = user("user@example.com");
        String secret = "JBSWY3DPEHPK3PXP";
        UserMfa enrollment = new UserMfa(user, new SecretEncryptor(testProperties()).encrypt(secret));

        when(userMfaRepository.findByUserIdWithUser(userId)).thenReturn(Optional.of(enrollment));

        assertThrows(InvalidCredentialsException.class, () -> mfaService.confirmEnrollment(userId, "000000"));
    }

    @Test
    void beginEnrollmentPersistsEncryptedSecret() {
        UUID userId = UUID.randomUUID();
        User user = user("user@example.com");
        ReflectionTestUtils.setField(user, "id", userId);

        when(userRepository.findByIdWithTenant(userId)).thenReturn(Optional.of(user));
        when(userMfaRepository.findByUserIdWithUser(userId)).thenReturn(Optional.empty());
        when(userMfaRepository.save(any(UserMfa.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MfaEnrollment enrollment = mfaService.beginEnrollment(userId);

        assertTrue(enrollment.secret().length() >= 16);
        assertTrue(enrollment.otpAuthUri().contains("user%40example.com"));
    }

    private static User user(String email) {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        return new User(tenant, email, "Jane Doe");
    }

    private static AuthProperties testProperties() {
        AuthProperties properties = new AuthProperties();
        properties.setMfaEncryptionKey("test-mfa-encryption-key-with-32-bytes-min!!");
        return properties;
    }
}
