package com.brightsso.auth.oauth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PkceSupportTest {

    @Test
    void verifyS256AcceptsMatchingVerifier() {
        String verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
        String challenge = PkceSupport.createS256Challenge(verifier);

        assertTrue(PkceSupport.verifyS256(verifier, challenge));
    }

    @Test
    void verifyS256RejectsMismatchedVerifier() {
        String challenge = PkceSupport.createS256Challenge("verifier-one");

        assertFalse(PkceSupport.verifyS256("verifier-two", challenge));
    }
}
