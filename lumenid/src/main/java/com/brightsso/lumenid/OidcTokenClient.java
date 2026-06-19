package com.brightsso.lumenid;

import com.brightsso.lumenid.internal.OidcTokenResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class OidcTokenClient {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final BrightPlateformConfig config;
    private final HttpClient httpClient;

    public OidcTokenClient(BrightPlateformConfig config) {
        this(config, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    OidcTokenClient(BrightPlateformConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
    }

    public OidcTokens exchangeAuthorizationCode(String code, String codeVerifier) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        form.put("redirect_uri", config.redirectUri().toString());
        form.put("client_id", config.clientId());
        form.put("code_verifier", codeVerifier);
        return postTokenRequest(form);
    }

    public OidcTokens refreshTokens(String refreshToken) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "refresh_token");
        form.put("refresh_token", refreshToken);
        form.put("client_id", config.clientId());
        return postTokenRequest(form);
    }

    private OidcTokens postTokenRequest(Map<String, String> form) {
        URI tokenEndpoint = config.issuer().resolve("/oauth2/token");
        HttpRequest request = HttpRequest.newBuilder(tokenEndpoint)
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(formEncode(form)))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            OidcTokenResponse tokenResponse = OBJECT_MAPPER.readValue(response.body(), OidcTokenResponse.class);

            if (tokenResponse.hasError()) {
                throw new OidcException(tokenResponse.error() + ": " + tokenResponse.errorDescription());
            }
            if (response.statusCode() >= 400) {
                throw new OidcException("Token endpoint returned HTTP " + response.statusCode());
            }
            if (tokenResponse.accessToken() == null || tokenResponse.accessToken().isBlank()) {
                throw new OidcException("Token endpoint response did not include access_token");
            }

            return new OidcTokens(
                    tokenResponse.accessToken(),
                    tokenResponse.refreshToken(),
                    tokenResponse.idToken(),
                    tokenResponse.expiresIn(),
                    tokenResponse.tokenType() != null ? tokenResponse.tokenType() : "Bearer",
                    tokenResponse.scope()
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OidcException("Token endpoint call was interrupted", ex);
        } catch (IOException ex) {
            throw new OidcException("Failed to call token endpoint", ex);
        }
    }

    private static String formEncode(Map<String, String> form) {
        return form.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
