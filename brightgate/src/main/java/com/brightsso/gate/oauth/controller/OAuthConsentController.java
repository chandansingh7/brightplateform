package com.brightsso.gate.oauth.controller;

import com.brightsso.gate.oauth.LoginSession;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.oauth.service.OAuthConsentService;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.service.ClientApplicationService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Controller
public class OAuthConsentController {

    private final OAuth2AuthorizationService authorizationService;
    private final OAuthConsentService consentService;
    private final ClientApplicationService clientApplicationService;

    public OAuthConsentController(
            OAuth2AuthorizationService authorizationService,
            OAuthConsentService consentService,
            ClientApplicationService clientApplicationService
    ) {
        this.authorizationService = authorizationService;
        this.consentService = consentService;
        this.clientApplicationService = clientApplicationService;
    }

    @GetMapping("/oauth2/consent")
    public String consentPage(HttpSession session, Model model) {
        AuthorizeRequest request = requireAuthorizeRequest(session);
        if (authorizationService.currentUserId(session) == null) {
            return "redirect:/login";
        }

        ClientApplication client = clientApplicationService.requireEnabledClient(request.clientId());
        model.addAttribute("clientName", client.getName());
        model.addAttribute("clientId", client.getClientId());
        model.addAttribute("scopes", scopeList(request.scope()));
        model.addAttribute("redirectUri", request.redirectUri());
        return "consent";
    }

    @PostMapping("/oauth2/consent")
    public void handleConsent(
            @RequestParam(defaultValue = "approve") String decision,
            HttpSession session,
            HttpServletResponse response
    ) throws IOException {
        AuthorizeRequest request = requireAuthorizeRequest(session);
        if ("approve".equals(decision)) {
            consentService.grantConsent(session, request.clientId(), request.scope());
            response.sendRedirect("/oauth2/authorize?" + session.getAttribute(LoginSession.AUTHORIZE_QUERY));
            return;
        }

        URI denied = UriComponentsBuilder.fromUriString(request.redirectUri())
                .queryParam("error", "access_denied")
                .queryParam("error_description", "User denied access")
                .queryParam("state", request.state())
                .build(true)
                .toUri();
        response.sendRedirect(denied.toString());
    }

    private AuthorizeRequest requireAuthorizeRequest(HttpSession session) {
        Object savedQuery = session.getAttribute(LoginSession.AUTHORIZE_QUERY);
        if (!(savedQuery instanceof String query) || query.isBlank()) {
            throw new IllegalStateException("Missing OAuth authorize request in session");
        }
        return AuthorizeRequest.parse(query);
    }

    private static List<String> scopeList(String scope) {
        return Arrays.stream(scope.trim().split("\\s+"))
                .filter(part -> !part.isBlank())
                .toList();
    }

    private record AuthorizeRequest(
            String responseType,
            String clientId,
            String redirectUri,
            String scope,
            String state,
            String codeChallenge,
            String codeChallengeMethod
    ) {
        static AuthorizeRequest parse(String query) {
            var params = UriComponentsBuilder.fromUriString("?" + query).build(true).getQueryParams();
            return new AuthorizeRequest(
                    params.getFirst("response_type"),
                    params.getFirst("client_id"),
                    params.getFirst("redirect_uri"),
                    params.getFirst("scope"),
                    params.getFirst("state"),
                    params.getFirst("code_challenge"),
                    params.getFirst("code_challenge_method")
            );
        }
    }
}
