package com.brightsso.auth.token;

import java.time.Instant;

public record IssuedTokens(
        String accessToken,
        String refreshToken,
        Instant accessTokenExpiresAt,
        Instant refreshTokenExpiresAt
) {
}
