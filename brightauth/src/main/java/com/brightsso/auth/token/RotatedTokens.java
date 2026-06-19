package com.brightsso.auth.token;

import com.brightsso.identity.domain.User;

public record RotatedTokens(
        User user,
        IssuedTokens tokens,
        String scope
) {
}
