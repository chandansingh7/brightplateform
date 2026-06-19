package com.brightsso.auth.oauth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public final class PkceSupport {

    private PkceSupport() {
    }

    public static String createS256Challenge(String codeVerifier) {
        return base64UrlEncode(sha256(codeVerifier));
    }

    public static boolean verifyS256(String codeVerifier, String codeChallenge) {
        if (codeVerifier == null || codeVerifier.isBlank() || codeChallenge == null || codeChallenge.isBlank()) {
            return false;
        }
        return constantTimeEquals(createS256Challenge(codeVerifier), codeChallenge);
    }

    private static byte[] sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(value.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private static String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean constantTimeEquals(String left, String right) {
        if (left.length() != right.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < left.length(); i++) {
            result |= left.charAt(i) ^ right.charAt(i);
        }
        return result == 0;
    }
}
