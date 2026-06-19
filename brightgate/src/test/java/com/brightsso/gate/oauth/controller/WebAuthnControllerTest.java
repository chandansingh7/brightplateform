package com.brightsso.gate.oauth.controller;

import com.brightsso.gate.oauth.LoginStep;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.oauth.service.WebAuthnService;
import com.brightsso.gate.scim.ScimAuthFilter;
import com.brightsso.gate.security.InternalApiAuthFilter;
import com.brightsso.gate.security.PortalAuthFilter;
import com.brightsso.gate.security.RateLimitFilter;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WebAuthnController.class)
@AutoConfigureMockMvc(addFilters = false)
class WebAuthnControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WebAuthnService webAuthnService;

    @MockitoBean
    private OAuth2AuthorizationService authorizationService;

    @MockitoBean
    private PortalAuthFilter portalAuthFilter;

    @MockitoBean
    private RateLimitFilter rateLimitFilter;

    @MockitoBean
    private ScimAuthFilter scimAuthFilter;

    @MockitoBean
    private InternalApiAuthFilter internalApiAuthFilter;

    @Test
    void finishAuthenticationReturnsJsonRedirectWithoutServerRedirect() throws Exception {
        User user = new User(new Tenant("Default", "default"), "user@example.com", "User");
        when(webAuthnService.finishAuthentication(any(), any(), any())).thenReturn(user);
        when(authorizationService.completeAuthenticatedLogin(any(), eq(user), any(AuditContext.class)))
                .thenReturn(LoginStep.COMPLETED);
        when(authorizationService.postLoginRedirect(any())).thenReturn(URI.create("/oauth2/authorize?client_id=demo"));

        mockMvc.perform(post("/webauthn/authenticate/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "credential": {
                                    "id": "cred-id",
                                    "type": "public-key",
                                    "response": {}
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redirect").value("/oauth2/authorize?client_id=demo"));

        verify(authorizationService).postLoginRedirect(any());
    }

    @Test
    void finishAuthenticationReturnsMfaRedirectWhenRequired() throws Exception {
        User user = new User(new Tenant("Default", "default"), "user@example.com", "User");
        when(webAuthnService.finishAuthentication(any(), any(), any())).thenReturn(user);
        when(authorizationService.completeAuthenticatedLogin(any(), eq(user), any(AuditContext.class)))
                .thenReturn(LoginStep.MFA_REQUIRED);

        mockMvc.perform(post("/webauthn/authenticate/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "credential": {
                                    "id": "cred-id",
                                    "type": "public-key",
                                    "response": {}
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redirect").value("/login/mfa"));

        verify(authorizationService, never()).postLoginRedirect(any());
    }
}
