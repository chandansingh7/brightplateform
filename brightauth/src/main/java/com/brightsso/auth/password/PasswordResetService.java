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
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PasswordResetService {

    private final UserRepository userRepository;
    private final UserTokenRepository userTokenRepository;
    private final CredentialService credentialService;
    private final EmailService emailService;
    private final AuthProperties authProperties;
    private final AuditLogService auditLogService;

    public PasswordResetService(
            UserRepository userRepository,
            UserTokenRepository userTokenRepository,
            CredentialService credentialService,
            EmailService emailService,
            AuthProperties authProperties,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.userTokenRepository = userTokenRepository;
        this.credentialService = credentialService;
        this.emailService = emailService;
        this.authProperties = authProperties;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public void requestPasswordReset(String email, AuditContext auditContext) {
        String normalizedEmail = UserService.normalizeEmail(email);
        Optional<User> user = userRepository.findByTenantIdAndEmail(DefaultTenant.ID, normalizedEmail);
        if (user.isEmpty() || !user.get().isEnabled()) {
            auditLogService.record(
                    auditContext,
                    AuditAction.USER_PASSWORD_RESET_REQUESTED,
                    "user",
                    normalizedEmail,
                    "Password reset requested for unknown or disabled account"
            );
            return;
        }

        String rawToken = TokenHasher.generateToken();
        UserToken token = new UserToken(
                user.get().getId(),
                TokenHasher.hash(rawToken),
                UserTokenType.PASSWORD_RESET,
                Instant.now().plus(authProperties.getPasswordResetTokenTtl())
        );
        userTokenRepository.save(token);

        String resetUrl = authProperties.getIssuer().resolve("/login/reset?token=" + rawToken).toString();
        emailService.sendPasswordResetEmail(normalizedEmail, resetUrl);

        auditLogService.record(
                auditContext,
                AuditAction.USER_PASSWORD_RESET_REQUESTED,
                "user",
                user.get().getId().toString(),
                "Password reset email sent"
        );
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword, AuditContext auditContext) {
        UserToken token = requireValidToken(rawToken, UserTokenType.PASSWORD_RESET);
        credentialService.setPassword(token.getUserId(), newPassword);
        token.markUsed();
        userTokenRepository.save(token);

        auditLogService.record(
                auditContext,
                AuditAction.USER_PASSWORD_RESET_COMPLETED,
                "user",
                token.getUserId().toString(),
                "Password reset completed"
        );
    }

    @Transactional(readOnly = true)
    public boolean isValidPasswordResetToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        return userTokenRepository.findByTokenHashAndTokenType(TokenHasher.hash(rawToken), UserTokenType.PASSWORD_RESET)
                .filter(token -> !token.isUsed() && !token.isExpired())
                .isPresent();
    }

    @Transactional
    public void sendEmailVerification(UUID userId, AuditContext auditContext) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(InvalidCredentialsException::new);
        if (user.isEmailVerified()) {
            return;
        }

        String rawToken = TokenHasher.generateToken();
        UserToken token = new UserToken(
                userId,
                TokenHasher.hash(rawToken),
                UserTokenType.EMAIL_VERIFICATION,
                Instant.now().plus(authProperties.getEmailVerificationTokenTtl())
        );
        userTokenRepository.save(token);

        String verifyUrl = authProperties.getIssuer().resolve("/login/verify-email?token=" + rawToken).toString();
        emailService.sendEmailVerificationEmail(user.getEmail(), verifyUrl);

        auditLogService.record(
                auditContext,
                AuditAction.USER_EMAIL_VERIFICATION_SENT,
                "user",
                userId.toString(),
                "Email verification sent"
        );
    }

    @Transactional
    public void verifyEmail(String rawToken, AuditContext auditContext) {
        UserToken token = requireValidToken(rawToken, UserTokenType.EMAIL_VERIFICATION);
        User user = userRepository.findByIdWithTenant(token.getUserId())
                .orElseThrow(InvalidCredentialsException::new);
        user.markEmailVerified();
        userRepository.save(user);
        token.markUsed();
        userTokenRepository.save(token);

        auditLogService.record(
                auditContext,
                AuditAction.USER_EMAIL_VERIFIED,
                "user",
                user.getId().toString(),
                "Email address verified"
        );
    }

    private UserToken requireValidToken(String rawToken, UserTokenType tokenType) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidCredentialsException();
        }
        UserToken token = userTokenRepository.findByTokenHashAndTokenType(TokenHasher.hash(rawToken), tokenType)
                .orElseThrow(InvalidCredentialsException::new);
        if (token.isUsed() || token.isExpired()) {
            throw new InvalidCredentialsException();
        }
        return token;
    }
}
