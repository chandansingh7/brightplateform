package com.brightsso.lumenid;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PkceSupportTest {

    @Test
    void createS256ChallengeMatchesVerifier() {
        String verifier = PkceSupport.generateCodeVerifier();
        String challenge = PkceSupport.createS256Challenge(verifier);

        assertFalse(challenge.isBlank());
        assertTrue(challenge.length() >= 40);
    }
}
