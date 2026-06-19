package com.brightsso.gate.portal;

import com.brightsso.identity.domain.ClientApplication;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalApplicationsControllerTest {

    @Test
    void buildIntegrationSnippetIncludesEnvPlaceholder() {
        ClientApplication app = new ClientApplication("brightstatus-local", "BrightStatus");
        app.addRedirectUri("http://localhost:8081/login/oauth2/code/brightstatus");

        String snippet = PortalApplicationsController.buildIntegrationSnippet(app, "http://localhost:8080");

        assertTrue(snippet.contains("issuer: http://localhost:8080"));
        assertTrue(snippet.contains("client-id: brightstatus-local"));
        assertTrue(snippet.contains("redirect-uri: http://localhost:8081/login/oauth2/code/brightstatus"));
        assertEquals(PortalSupport.JWT_SECRET_ENV_VAR, "${BRIGHTPLATEFORM_JWT_SECRET:}");
        assertTrue(snippet.contains("jwt-secret: ${BRIGHTPLATEFORM_JWT_SECRET:}"));
    }

    @Test
    void buildIntegrationSnippetUsesFallbackRedirectUri() {
        ClientApplication app = new ClientApplication("demo-app", "Demo");

        String snippet = PortalApplicationsController.buildIntegrationSnippet(app, "http://localhost:8080");

        assertTrue(snippet.contains("redirect-uri: https://your-app.example/login/oauth2/code/demo-app"));
    }
}
