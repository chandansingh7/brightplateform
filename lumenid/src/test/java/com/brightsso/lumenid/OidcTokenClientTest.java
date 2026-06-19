package com.brightsso.lumenid;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OidcTokenClientTest {

    private MockWebServer mockWebServer;
    private OidcTokenClient tokenClient;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        BrightPlateformConfig config = new BrightPlateformConfig(
                URI.create(mockWebServer.url("/").toString().replaceAll("/$", "")),
                "brightstatus-local",
                URI.create("http://localhost:8081/login/oauth2/code/brightstatus")
        );
        tokenClient = new OidcTokenClient(config);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void exchangeAuthorizationCodeParsesTokenResponse() throws InterruptedException {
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

        OidcTokens tokens = tokenClient.exchangeAuthorizationCode("auth-code", "code-verifier");

        assertEquals("access-token", tokens.accessToken());
        assertEquals("refresh-token", tokens.refreshToken());
        assertEquals("id-token", tokens.idToken());
        assertEquals(900, tokens.expiresInSeconds());
        assertEquals("openid profile", tokens.scope());

        RecordedRequest request = mockWebServer.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/oauth2/token", request.getPath());
        String body = request.getBody().readUtf8();
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("grant_type=authorization_code"));
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("code=auth-code"));
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("code_verifier=code-verifier"));
    }

    @Test
    void exchangeAuthorizationCodeThrowsOnOAuthError() {
        mockWebServer.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {
                          "error": "invalid_grant",
                          "error_description": "Authorization code expired"
                        }
                        """));

        assertThrows(OidcException.class, () ->
                tokenClient.exchangeAuthorizationCode("expired-code", "code-verifier"));
    }
}
