package com.brightsso.auth.mfa;

import com.brightsso.auth.email.EmailService;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.token.TokenHasher;
import com.brightsso.auth.token.UserToken;
import com.brightsso.auth.token.UserTokenRepository;
import com.brightsso.auth.token.UserTokenType;
import com.brightsso.identity.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class OtpMfaService {

    private static final Duration OTP_TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserTokenRepository userTokenRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final UserMfaRepository userMfaRepository;

    public OtpMfaService(
            UserTokenRepository userTokenRepository,
            EmailService emailService,
            SmsService smsService,
            UserMfaRepository userMfaRepository
    ) {
        this.userTokenRepository = userTokenRepository;
        this.emailService = emailService;
        this.smsService = smsService;
        this.userMfaRepository = userMfaRepository;
    }

    @Transactional
    public void sendLoginOtp(User user, MfaType mfaType) {
        String code = generateCode();
        UserTokenType tokenType = tokenTypeFor(mfaType);
        userTokenRepository.save(new UserToken(
                user.getId(),
                TokenHasher.hash(code),
                tokenType,
                Instant.now().plus(OTP_TTL)
        ));

        if (mfaType == MfaType.SMS_OTP) {
            UserMfa enrollment = userMfaRepository.findByUserIdWithUser(user.getId())
                    .orElseThrow(InvalidCredentialsException::new);
            smsService.sendOtp(requirePhone(enrollment), code);
            return;
        }

        emailService.sendMfaOtpEmail(user.getEmail(), code);
    }

    @Transactional
    public void verifyLoginOtp(UUID userId, MfaType mfaType, String code) {
        UserTokenType tokenType = tokenTypeFor(mfaType);
        UserToken token = userTokenRepository.findByTokenHashAndTokenType(TokenHasher.hash(code.trim()), tokenType)
                .filter(existing -> existing.getUserId().equals(userId))
                .filter(existing -> !existing.isUsed() && !existing.isExpired())
                .orElseThrow(InvalidCredentialsException::new);
        token.markUsed();
        userTokenRepository.save(token);
    }

    private static UserTokenType tokenTypeFor(MfaType mfaType) {
        return mfaType == MfaType.SMS_OTP ? UserTokenType.MFA_SMS_OTP : UserTokenType.MFA_EMAIL_OTP;
    }

    private static String generateCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private static String requirePhone(UserMfa enrollment) {
        if (enrollment.getPhoneNumber() == null || enrollment.getPhoneNumber().isBlank()) {
            throw new InvalidCredentialsException();
        }
        return enrollment.getPhoneNumber();
    }
}
