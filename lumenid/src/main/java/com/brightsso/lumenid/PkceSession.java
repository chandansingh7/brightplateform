package com.brightsso.lumenid;

public record PkceSession(
        String state,
        String codeVerifier
) {
}
