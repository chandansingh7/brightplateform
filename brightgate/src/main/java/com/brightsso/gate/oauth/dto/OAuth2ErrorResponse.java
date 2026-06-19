package com.brightsso.gate.oauth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OAuth2ErrorResponse(
        @JsonProperty("error") String error,
        @JsonProperty("error_description") String errorDescription
) {
}
