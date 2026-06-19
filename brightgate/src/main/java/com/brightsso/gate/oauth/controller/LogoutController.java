package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.token.RefreshTokenService;
import com.brightsso.gate.oauth.LoginSession;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@Controller
public class LogoutController {

    private final OAuth2AuthorizationService authorizationService;
    private final RefreshTokenService refreshTokenService;

    public LogoutController(
            OAuth2AuthorizationService authorizationService,
            RefreshTokenService refreshTokenService
    ) {
        this.authorizationService = authorizationService;
        this.refreshTokenService = refreshTokenService;
    }

    @GetMapping("/oauth2/logout")
    public String logout(
            @RequestParam(value = "post_logout_redirect_uri", required = false) String postLogoutRedirectUri,
            @RequestParam(value = "state", required = false) String state,
            HttpSession session
    ) {
        UUID userId = authorizationService.currentUserId(session);
        if (userId != null) {
            refreshTokenService.revokeAllForUser(userId);
        }

        session.removeAttribute(LoginSession.USER_ID);
        session.removeAttribute(LoginSession.MFA_PENDING_USER_ID);
        session.removeAttribute(LoginSession.MFA_TYPE);
        session.removeAttribute(LoginSession.AUTHORIZE_QUERY);
        session.removeAttribute(LoginSession.TENANT_ID);

        if (postLogoutRedirectUri != null && !postLogoutRedirectUri.isBlank()) {
            URI redirect = UriComponentsBuilder.fromUriString(postLogoutRedirectUri)
                    .queryParamIfPresent("state", state == null || state.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(state))
                    .build(true)
                    .toUri();
            return "redirect:" + redirect;
        }

        return "redirect:/login?message=signed_out";
    }
}
