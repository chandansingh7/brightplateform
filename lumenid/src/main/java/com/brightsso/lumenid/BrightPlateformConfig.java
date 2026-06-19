package com.brightsso.lumenid;

import java.net.URI;
import java.util.Objects;

public record BrightPlateformConfig(
        URI issuer,
        String clientId,
        URI redirectUri
) {

    public BrightPlateformConfig {
        Objects.requireNonNull(issuer, "issuer must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(redirectUri, "redirectUri must not be null");
    }
}
