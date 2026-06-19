package com.brightsso.auth.mfa;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class MfaService {

    private final UserMfaRepository userMfaRepository;
    private final UserRepository userRepository;
    private final TotpService totpService;
    private final SecretEncryptor secretEncryptor;
    private final OtpMfaService otpMfaService;

    @Autowired
    public MfaService(
            UserMfaRepository userMfaRepository,
            UserRepository userRepository,
            TotpService totpService,
            SecretEncryptor secretEncryptor,
            OtpMfaService otpMfaService
    ) {
        this.userMfaRepository = userMfaRepository;
        this.userRepository = userRepository;
        this.totpService = totpService;
        this.secretEncryptor = secretEncryptor;
        this.otpMfaService = otpMfaService;
    }

    @Transactional(readOnly = true)
    public boolean isMfaEnabled(UUID userId) {
        return userMfaRepository.findByUserIdWithUser(userId)
                .map(UserMfa::isEnabled)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public MfaType enabledMfaType(UUID userId) {
        return userMfaRepository.findByUserIdWithUser(userId)
                .filter(UserMfa::isEnabled)
                .map(UserMfa::getMfaType)
                .orElse(MfaType.TOTP);
    }

    @Transactional
    public MfaEnrollment beginEnrollment(UUID userId) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        String secret = totpService.generateSecret();
        String encrypted = secretEncryptor.encrypt(secret);
        UserMfa enrollment = userMfaRepository.findByUserIdWithUser(userId).orElse(null);
        if (enrollment == null) {
            enrollment = new UserMfa(user, encrypted);
        } else {
            enrollment.updateSecret(encrypted);
        }
        userMfaRepository.save(enrollment);

        String otpAuthUri = totpService.buildOtpAuthUri("BrightGate", user.getEmail(), secret);
        return new MfaEnrollment(secret, otpAuthUri);
    }

    @Transactional
    public void confirmEnrollment(UUID userId, String code) {
        UserMfa enrollment = requireEnrollment(userId);
        String secret = secretEncryptor.decrypt(enrollment.getEncryptedSecret());
        if (!totpService.verifyCode(secret, code)) {
            throw new InvalidCredentialsException();
        }
        enrollment.enable(MfaType.TOTP);
        userMfaRepository.save(enrollment);
    }

    @Transactional
    public void enrollEmailOtp(UUID userId) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        UserMfa enrollment = userMfaRepository.findByUserIdWithUser(userId).orElse(null);
        if (enrollment == null) {
            enrollment = new UserMfa(user, "email-otp");
        }
        enrollment.enable(MfaType.EMAIL_OTP);
        userMfaRepository.save(enrollment);
    }

    @Transactional
    public void enrollSmsOtp(UUID userId, String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new InvalidCredentialsException();
        }
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        UserMfa enrollment = userMfaRepository.findByUserIdWithUser(userId).orElse(null);
        if (enrollment == null) {
            enrollment = new UserMfa(user, "sms-otp");
        }
        enrollment.setPhoneNumber(phoneNumber.trim());
        enrollment.enable(MfaType.SMS_OTP);
        userMfaRepository.save(enrollment);
    }

    @Transactional
    public void sendLoginOtp(User user) {
        UserMfa enrollment = requireEnabledEnrollment(user.getId());
        otpMfaService.sendLoginOtp(user, enrollment.getMfaType());
    }

    @Transactional(readOnly = true)
    public void verifyLoginCode(UUID userId, String code) {
        UserMfa enrollment = requireEnabledEnrollment(userId);
        if (enrollment.getMfaType() == MfaType.TOTP) {
            String secret = secretEncryptor.decrypt(enrollment.getEncryptedSecret());
            if (!totpService.verifyCode(secret, code)) {
                throw new InvalidCredentialsException();
            }
            return;
        }
        otpMfaService.verifyLoginOtp(userId, enrollment.getMfaType(), code);
    }

    private UserMfa requireEnrollment(UUID userId) {
        return userMfaRepository.findByUserIdWithUser(userId)
                .orElseThrow(() -> new AuthException("MFA is not enrolled for user: " + userId));
    }

    private UserMfa requireEnabledEnrollment(UUID userId) {
        UserMfa enrollment = requireEnrollment(userId);
        if (!enrollment.isEnabled()) {
            throw new AuthException("MFA is not enabled for user: " + userId);
        }
        return enrollment;
    }
}
