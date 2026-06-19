package com.brightsso.auth.email;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "bright.plateform.mail", name = "enabled", havingValue = "true")
public class SmtpEmailService implements EmailService {

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;

    public SmtpEmailService(JavaMailSender mailSender, MailProperties mailProperties) {
        this.mailSender = mailSender;
        this.mailProperties = mailProperties;
    }

    @Override
    public void sendPasswordResetEmail(String recipientEmail, String resetUrl) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.getFrom());
        message.setTo(recipientEmail);
        message.setSubject("Reset your BrightGate password");
        message.setText("Use this link to reset your password (expires in 1 hour):\n\n" + resetUrl);
        mailSender.send(message);
    }

    @Override
    public void sendEmailVerificationEmail(String recipientEmail, String verificationUrl) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.getFrom());
        message.setTo(recipientEmail);
        message.setSubject("Verify your BrightGate email");
        message.setText("Confirm your email address:\n\n" + verificationUrl);
        mailSender.send(message);
    }

    @Override
    public void sendMfaOtpEmail(String recipientEmail, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.getFrom());
        message.setTo(recipientEmail);
        message.setSubject("Your BrightGate sign-in code");
        message.setText("Your verification code is: " + code + "\n\nIt expires in 10 minutes.");
        mailSender.send(message);
    }
}
