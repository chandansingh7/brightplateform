package com.brightsso.identity.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;

@Service
public class ClientSecretService {

    private static final int SECRET_BYTES = 32;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    public String generatePlainSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String plainSecret) {
        requireNonBlank(plainSecret, "Client secret must not be blank");
        return passwordEncoder.encode(plainSecret);
    }

    public boolean matches(String plainSecret, String secretHash) {
        if (plainSecret == null || plainSecret.isBlank() || secretHash == null || secretHash.isBlank()) {
            return false;
        }
        return passwordEncoder.matches(plainSecret, secretHash);
    }

    private static void requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
