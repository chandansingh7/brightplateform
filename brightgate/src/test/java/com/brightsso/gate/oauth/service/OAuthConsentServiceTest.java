package com.brightsso.gate.oauth.service;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OAuthConsentServiceTest {

    private OAuthConsentService consentService;
    private HttpSession session;

    @BeforeEach
    void setUp() {
        consentService = new OAuthConsentService();
        session = new MockHttpSession();
    }

    @Test
    void hasConsentReturnsFalseBeforeGrant() {
        assertFalse(consentService.hasConsent(session, "my-app", "openid profile"));
    }

    @Test
    void grantConsentAllowsMatchingScopeOrder() {
        consentService.grantConsent(session, "my-app", "profile openid");

        assertTrue(consentService.hasConsent(session, "my-app", "openid profile"));
    }

    @Test
    void revokeConsentRemovesGrant() {
        consentService.grantConsent(session, "my-app", "openid profile");
        consentService.revokeConsent(session, "my-app", "openid profile");

        assertFalse(consentService.hasConsent(session, "my-app", "openid profile"));
    }

    @Test
    void grantConsentMatchesUrlEncodedScopeFromAuthorizeQuery() {
        consentService.grantConsent(session, "my-app", "openid%20profile");

        assertTrue(consentService.hasConsent(session, "my-app", "openid profile"));
    }
}
