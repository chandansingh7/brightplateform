package com.brightsso.auth.password;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.credential.CredentialService;
import com.brightsso.auth.email.EmailService;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.token.TokenHasher;
import com.brightsso.auth.token.UserToken;
import com.brightsso.auth.token.UserTokenRepository;
import com.brightsso.auth.token.UserTokenType;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserTokenRepository userTokenRepository;
    @Mock
    private CredentialService credentialService;
    @Mock
    private EmailService emailService;
    @Mock
    private AuditLogService auditLogService;

    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setPasswordResetTokenTtl(Duration.ofHours(1));
        passwordResetService = new PasswordResetService(
                userRepository,
                userTokenRepository,
                credentialService,
                emailService,
                properties,
                auditLogService
        );
    }

    @Test
    void requestPasswordResetSendsEmailForKnownUser() {
        User user = user();
        when(userRepository.findByTenantIdAndEmail(DefaultTenant.ID, "user@example.com")).thenReturn(Optional.of(user));
        when(userTokenRepository.save(any(UserToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        passwordResetService.requestPasswordReset(
                "user@example.com",
                com.brightsso.identity.audit.AuditContext.anonymous(null, null)
        );

        ArgumentCaptor<UserToken> captor = ArgumentCaptor.forClass(UserToken.class);
        verify(userTokenRepository).save(captor.capture());
        assertEquals(UserTokenType.PASSWORD_RESET, captor.getValue().getTokenType());
        verify(emailService).sendPasswordResetEmail(
                org.mockito.ArgumentMatchers.eq("user@example.com"),
                org.mockito.ArgumentMatchers.contains("/login/reset?token=")
        );
    }

    @Test
    void resetPasswordUpdatesCredentialAndMarksTokenUsed() {
        String rawToken = "raw-token-value";
        UserToken token = new UserToken(
                USER_ID,
                TokenHasher.hash(rawToken),
                UserTokenType.PASSWORD_RESET,
                java.time.Instant.now().plusSeconds(3600)
        );
        when(userTokenRepository.findByTokenHashAndTokenType(TokenHasher.hash(rawToken), UserTokenType.PASSWORD_RESET))
                .thenReturn(Optional.of(token));
        when(userTokenRepository.save(token)).thenReturn(token);

        passwordResetService.resetPassword(
                rawToken,
                "new-password-value",
                com.brightsso.identity.audit.AuditContext.anonymous(null, null)
        );

        verify(credentialService).setPassword(USER_ID, "new-password-value");
        assertTrue(token.isUsed());
    }

    @Test
    void resetPasswordRejectsInvalidToken() {
        when(userTokenRepository.findByTokenHashAndTokenType(any(), any())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> passwordResetService.resetPassword(
                "bad-token",
                "new-password",
                com.brightsso.identity.audit.AuditContext.anonymous(null, null)
        ));
    }

    private static User user() {
        com.brightsso.identity.domain.Tenant tenant = new com.brightsso.identity.domain.Tenant("Default", "default");
        User user = new User(tenant, "user@example.com", "Jane Doe");
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }
}
