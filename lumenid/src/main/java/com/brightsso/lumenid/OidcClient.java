package com.brightsso.lumenid;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class OidcClient {

    private final BrightPlateformConfig config;
    private final OidcTokenClient tokenClient;

    public OidcClient(BrightPlateformConfig config) {
        this(config, new OidcTokenClient(config));
    }

    OidcClient(BrightPlateformConfig config, OidcTokenClient tokenClient) {
        this.config = config;
        this.tokenClient = tokenClient;
    }

    public LoginRequest beginLogin() {
        String state = generateState();
        String codeVerifier = PkceSupport.generateCodeVerifier();
        String codeChallenge = PkceSupport.createS256Challenge(codeVerifier);
        PkceSession session = new PkceSession(state, codeVerifier);
        URI authorizationUrl = buildAuthorizationUrl(state, codeChallenge);
        return new LoginRequest(authorizationUrl, session);
    }

    public URI buildAuthorizationUrl(String state, String codeChallenge) {
        String encodedState = encode(state);
        String encodedChallenge = encode(codeChallenge);
        String encodedRedirect = encode(config.redirectUri().toString());

        String url = config.issuer()
                + "/oauth2/authorize"
                + "?response_type=code"
                + "&client_id=" + encode(config.clientId())
                + "&redirect_uri=" + encodedRedirect
                + "&scope=openid%20profile"
                + "&state=" + encodedState
                + "&code_challenge=" + encodedChallenge
                + "&code_challenge_method=S256";

        return URI.create(url);
    }

    public OidcTokens handleAuthorizationCallback(URI callbackUri, PkceSession session) {
        Map<String, String> params = parseQueryParameters(callbackUri);

        String returnedState = params.get("state");
        if (returnedState == null || !returnedState.equals(session.state())) {
            throw new OidcException("OAuth state mismatch");
        }

        String error = params.get("error");
        if (error != null && !error.isBlank()) {
            String description = params.getOrDefault("error_description", "Authorization failed");
            throw new OidcException(error + ": " + description);
        }

        String code = params.get("code");
        if (code == null || code.isBlank()) {
            throw new OidcException("Authorization callback did not include code");
        }

        return tokenClient.exchangeAuthorizationCode(code, session.codeVerifier());
    }

    public OidcTokens refreshTokens(String refreshToken) {
        return tokenClient.refreshTokens(refreshToken);
    }

    public String generateState() {
        return java.util.UUID.randomUUID().toString();
    }

    private static Map<String, String> parseQueryParameters(URI callbackUri) {
        String query = callbackUri.getRawQuery();
        if (query == null || query.isBlank()) {
            throw new OidcException("Authorization callback did not include query parameters");
        }

        Map<String, String> params = new HashMap<>();
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                params.put(
                        URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                );
            }
        }
        return params;
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
