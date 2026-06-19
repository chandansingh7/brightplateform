package com.brightsso.auth.mfa;

import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpServiceTest {

    private final TotpService totpService = new TotpService();

    @Test
    void buildOtpAuthUriContainsIssuerAndEmail() {
        String uri = totpService.buildOtpAuthUri("BrightGate", "user@example.com", "JBSWY3DPEHPK3PXP");

        assertTrue(uri.startsWith("otpauth://totp/"));
        assertTrue(uri.contains("user%40example.com"));
        assertTrue(uri.contains("secret=JBSWY3DPEHPK3PXP"));
    }

    @Test
    void verifyCodeRejectsInvalidFormat() {
        assertFalse(totpService.verifyCode("JBSWY3DPEHPK3PXP", "abc"));
    }
}
