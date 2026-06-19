package com.brightsso.identity.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecureTokenHasherTest {

    @Test
    void generateTokenProducesDistinctValues() {
        String first = SecureTokenHasher.generateToken();
        String second = SecureTokenHasher.generateToken();
        assertNotEquals(first, second);
        assertTrue(first.length() >= 32);
    }

    @Test
    void hashIsDeterministic() {
        assertEquals(SecureTokenHasher.hash("abc"), SecureTokenHasher.hash("abc"));
        assertNotEquals(SecureTokenHasher.hash("abc"), SecureTokenHasher.hash("def"));
    }
}
