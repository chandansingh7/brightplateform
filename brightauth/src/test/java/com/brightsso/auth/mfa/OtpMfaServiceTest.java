package com.brightsso.auth.mfa;

import com.brightsso.auth.email.EmailService;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.token.UserToken;
import com.brightsso.auth.token.UserTokenRepository;
import com.brightsso.auth.token.UserTokenType;
import com.brightsso.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpMfaServiceTest {

    @Mock
    private UserTokenRepository userTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private SmsService smsService;

    @Mock
    private UserMfaRepository userMfaRepository;

    @InjectMocks
    private OtpMfaService otpMfaService;

    @Test
    void sendLoginOtpEmailsUser() {
        User user = org.mockito.Mockito.mock(User.class);
        UUID userId = UUID.randomUUID();
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("user@example.com");
        when(userTokenRepository.save(any(UserToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        otpMfaService.sendLoginOtp(user, MfaType.EMAIL_OTP);

        verify(emailService).sendMfaOtpEmail(eq("user@example.com"), any(String.class));
    }

    @Test
    void verifyLoginOtpMarksTokenUsed() {
        UUID userId = UUID.randomUUID();
        UserToken token = new UserToken(userId, "hash", UserTokenType.MFA_EMAIL_OTP, Instant.now().plusSeconds(600));
        when(userTokenRepository.findByTokenHashAndTokenType(any(), any())).thenReturn(Optional.of(token));
        when(userTokenRepository.save(token)).thenReturn(token);

        otpMfaService.verifyLoginOtp(userId, MfaType.EMAIL_OTP, "123456");

        verify(userTokenRepository).save(token);
    }

    @Test
    void sendLoginOtpSmsRequiresPhoneNumber() {
        User user = org.mockito.Mockito.mock(User.class);
        UUID userId = UUID.randomUUID();
        when(user.getId()).thenReturn(userId);
        UserMfa enrollment = org.mockito.Mockito.mock(UserMfa.class);
        when(enrollment.getPhoneNumber()).thenReturn(" ");
        when(userMfaRepository.findByUserIdWithUser(userId)).thenReturn(Optional.of(enrollment));
        when(userTokenRepository.save(any(UserToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(InvalidCredentialsException.class,
                () -> otpMfaService.sendLoginOtp(user, MfaType.SMS_OTP));
    }
}
