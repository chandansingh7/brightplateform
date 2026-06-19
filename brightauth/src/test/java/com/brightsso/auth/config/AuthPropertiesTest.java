package com.brightsso.auth.config;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthPropertiesTest {

    @Test
    void validateRejectsMissingJwtSecret() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret(" ");

        assertThrows(IllegalStateException.class, properties::validate);
    }

    @Test
    void defaultsMatchExpectedValues() {
        AuthProperties properties = new AuthProperties();

        assertEquals(URI.create("http://localhost:8080"), properties.getIssuer());
        assertEquals(Duration.ofMinutes(15), properties.getAccessTokenTtl());
        assertEquals(Duration.ofDays(7), properties.getRefreshTokenTtl());
        assertEquals(Duration.ofMinutes(5), properties.getAuthorizationCodeTtl());
        assertEquals(5, properties.getMaxFailedLoginAttempts());
    }
}
