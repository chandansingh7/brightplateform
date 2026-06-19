package com.brightsso.lumenid;

public record OidcTokens(
        String accessToken,
        String refreshToken,
        String idToken,
        long expiresInSeconds,
        String tokenType,
        String scope
) {
}
