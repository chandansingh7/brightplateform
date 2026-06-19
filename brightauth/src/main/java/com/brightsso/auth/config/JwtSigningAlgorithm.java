package com.brightsso.auth.config;

public enum JwtSigningAlgorithm {
    HS256,
    RS256;

    public static JwtSigningAlgorithm from(String value) {
        if (value == null || value.isBlank()) {
            return HS256;
        }
        return JwtSigningAlgorithm.valueOf(value.trim().toUpperCase());
    }
}
