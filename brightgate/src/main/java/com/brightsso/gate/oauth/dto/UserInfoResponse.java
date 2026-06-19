package com.brightsso.gate.oauth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserInfoResponse(
        @JsonProperty("sub") String subject,
        @JsonProperty("email") String email,
        @JsonProperty("name") String name,
        @JsonProperty("tenant_id") String tenantId
) {
}
