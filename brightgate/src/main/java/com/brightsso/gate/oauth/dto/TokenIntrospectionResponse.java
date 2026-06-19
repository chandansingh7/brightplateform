package com.brightsso.gate.oauth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenIntrospectionResponse(
        @JsonProperty("active") boolean active,
        @JsonProperty("sub") String subject,
        @JsonProperty("client_id") String clientId,
        @JsonProperty("scope") String scope,
        @JsonProperty("grant_type") String grantType,
        @JsonProperty("iss") String issuer,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("exp") Long expiresAtEpochSeconds,
        @JsonProperty("iat") Long issuedAtEpochSeconds
) {
}
