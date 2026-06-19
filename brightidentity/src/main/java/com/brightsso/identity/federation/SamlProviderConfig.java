package com.brightsso.identity.federation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SamlProviderConfig(
        String metadataUrl,
        String entityId,
        String ssoUrl,
        String certificatePem
) {
}
