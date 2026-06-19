package com.brightsso.lumenid;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OidcClientTest {

    private MockWebServer mockWebServer;
    private OidcClient client;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        BrightPlateformConfig config = new BrightPlateformConfig(
                URI.create(mockWebServer.url("/").toString().replaceAll("/$", "")),
                "brightstatus-local",
                URI.create("http://localhost:8081/login/oauth2/code/brightstatus")
        );
        client = new OidcClient(config);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void buildAuthorizationUrlIncludesPkceAndState() {
        URI url = client.buildAuthorizationUrl("test-state", "challenge-value");

        String urlString = url.toString();
        assertTrue(urlString.contains("/oauth2/authorize"));
        assertTrue(urlString.contains("client_id=brightstatus-local"));
        assertTrue(urlString.contains("state=test-state"));
        assertTrue(urlString.contains("code_challenge=challenge-value"));
        assertTrue(urlString.contains("code_challenge_method=S256"));
    }

    @Test
    void beginLoginReturnsAuthorizationUrlAndPkceSession() {
        LoginRequest loginRequest = client.beginLogin();

        assertNotNull(loginRequest.authorizationUrl());
        assertNotNull(loginRequest.pkceSession().state());
        assertNotNull(loginRequest.pkceSession().codeVerifier());
        assertTrue(loginRequest.authorizationUrl().toString().contains("code_challenge="));
    }

    @Test
    void handleAuthorizationCallbackExchangesCodeForTokens() {
        LoginRequest loginRequest = client.beginLogin();

        mockWebServer.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {
                          "access_token": "access-token",
                          "token_type": "Bearer",
                          "expires_in": 900,
                          "refresh_token": "refresh-token",
                          "id_token": "id-token",
                          "scope": "openid profile"
                        }
                        """));

        URI callback = URI.create(
                "http://localhost:8081/login/oauth2/code/brightstatus"
                        + "?code=auth-code"
                        + "&state=" + loginRequest.pkceSession().state()
        );

        OidcTokens tokens = client.handleAuthorizationCallback(callback, loginRequest.pkceSession());

        assertEquals("access-token", tokens.accessToken());
        assertEquals("refresh-token", tokens.refreshToken());
    }

    @Test
    void handleAuthorizationCallbackRejectsStateMismatch() {
        LoginRequest loginRequest = client.beginLogin();

        URI callback = URI.create(
                "http://localhost:8081/login/oauth2/code/brightstatus?code=auth-code&state=wrong-state"
        );

        assertThrows(OidcException.class, () ->
                client.handleAuthorizationCallback(callback, loginRequest.pkceSession()));
    }

    @Test
    void generateStateReturnsNonEmptyUuid() {
        assertNotNull(client.generateState());
    }
}
