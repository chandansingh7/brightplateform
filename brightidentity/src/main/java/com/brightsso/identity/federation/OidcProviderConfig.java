package com.brightsso.identity.federation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OidcProviderConfig(
        String issuer,
        String clientId,
        String clientSecretEnv,
        List<String> scopes,
        String authorizationUri,
        String tokenUri,
        String userInfoUri
) {
    public OidcProviderConfig {
        if (scopes == null || scopes.isEmpty()) {
            scopes = List.of("openid", "email", "profile");
        }
    }
}
