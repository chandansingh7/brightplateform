package com.brightsso.auth.mfa;

public record MfaEnrollment(
        String secret,
        String otpAuthUri
) {
}
