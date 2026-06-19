package com.brightsso.auth.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "bright.plateform.mail", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LoggingEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailService.class);

    @Override
    public void sendPasswordResetEmail(String recipientEmail, String resetUrl) {
        log.info("Password reset email (dev mode) to {} — open: {}", recipientEmail, resetUrl);
    }

    @Override
    public void sendEmailVerificationEmail(String recipientEmail, String verificationUrl) {
        log.info("Email verification (dev mode) to {} — open: {}", recipientEmail, verificationUrl);
    }

    @Override
    public void sendMfaOtpEmail(String recipientEmail, String code) {
        log.info("MFA OTP email (dev mode) to {} — code: {}", recipientEmail, code);
    }
}
