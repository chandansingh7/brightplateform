package com.brightsso.gate.oauth.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class OAuthConsentService {

    static final String SESSION_CONSENT_GRANTS = "BRIGHTGATE_OAUTH2_CONSENT_GRANTS";

    public boolean hasConsent(HttpSession session, String clientId, String scope) {
        Set<String> grants = consentGrants(session);
        return grants.contains(consentKey(clientId, scope));
    }

    public void grantConsent(HttpSession session, String clientId, String scope) {
        Set<String> grants = new HashSet<>(consentGrants(session));
        grants.add(consentKey(clientId, scope));
        session.setAttribute(SESSION_CONSENT_GRANTS, grants);
    }

    public void revokeConsent(HttpSession session, String clientId, String scope) {
        Set<String> grants = new HashSet<>(consentGrants(session));
        grants.remove(consentKey(clientId, scope));
        session.setAttribute(SESSION_CONSENT_GRANTS, grants);
    }

    public String consentKey(String clientId, String scope) {
        String decoded = URLDecoder.decode(scope, StandardCharsets.UTF_8);
        String normalizedScopes = Arrays.stream(decoded.trim().split("\\s+"))
                .filter(part -> !part.isBlank())
                .map(String::trim)
                .sorted()
                .collect(Collectors.joining(" "));
        return clientId + "|" + normalizedScopes;
    }

    @SuppressWarnings("unchecked")
    private static Set<String> consentGrants(HttpSession session) {
        Object value = session.getAttribute(SESSION_CONSENT_GRANTS);
        if (value instanceof Set<?> grants) {
            return (Set<String>) grants;
        }
        return Set.of();
    }
}
