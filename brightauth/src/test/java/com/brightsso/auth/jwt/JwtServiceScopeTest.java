package com.brightsso.auth.jwt;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceScopeTest {

    @Test
    void normalizeScopesAlwaysIncludesOpenId() {
        Set<String> scopes = JwtService.normalizeScopes(Set.of("profile", "email"));
        assertTrue(scopes.contains("openid"));
        assertTrue(scopes.contains("profile"));
        assertTrue(scopes.contains("email"));
    }

    @Test
    void parseScopeStringPreservesRequestedScopes() {
        Set<String> scopes = JwtService.parseScopeString("openid profile email");
        assertEquals(Set.of("openid", "profile", "email"), scopes);
    }
}
