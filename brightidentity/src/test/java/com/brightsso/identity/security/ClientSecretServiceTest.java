package com.brightsso.identity.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientSecretServiceTest {

    private final ClientSecretService clientSecretService = new ClientSecretService();

    @Test
    void generatePlainSecretReturnsUniqueValues() {
        String first = clientSecretService.generatePlainSecret();
        String second = clientSecretService.generatePlainSecret();

        assertNotNull(first);
        assertNotNull(second);
        assertNotEquals(first, second);
    }

    @Test
    void hashAndMatchesRoundTrip() {
        String plain = clientSecretService.generatePlainSecret();
        String hash = clientSecretService.hash(plain);

        assertTrue(clientSecretService.matches(plain, hash));
        assertFalse(clientSecretService.matches("wrong-secret", hash));
    }
}
