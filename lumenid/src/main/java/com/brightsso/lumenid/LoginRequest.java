package com.brightsso.lumenid;

import java.net.URI;

public record LoginRequest(
        URI authorizationUrl,
        PkceSession pkceSession
) {
}
