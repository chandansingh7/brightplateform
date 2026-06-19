package com.brightsso.auth.password;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService();

    @Test
    void hashProducesDifferentValueThanPlaintext() {
        String hash = passwordService.hash("secret-password");

        assertNotEquals("secret-password", hash);
        assertTrue(hash.startsWith("$2"));
    }

    @Test
    void matchesReturnsTrueForCorrectPassword() {
        String hash = passwordService.hash("secret-password");

        assertTrue(passwordService.matches("secret-password", hash));
    }

    @Test
    void matchesReturnsFalseForWrongPassword() {
        String hash = passwordService.hash("secret-password");

        assertFalse(passwordService.matches("wrong-password", hash));
    }

    @Test
    void hashRejectsBlankPassword() {
        assertThrows(IllegalArgumentException.class, () -> passwordService.hash(" "));
    }
}
