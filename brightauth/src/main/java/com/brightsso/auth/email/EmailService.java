package com.brightsso.auth.email;

public interface EmailService {

    void sendPasswordResetEmail(String recipientEmail, String resetUrl);

    void sendEmailVerificationEmail(String recipientEmail, String verificationUrl);

    void sendMfaOtpEmail(String recipientEmail, String code);
}
