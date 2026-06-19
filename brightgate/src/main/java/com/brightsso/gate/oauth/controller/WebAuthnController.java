package com.brightsso.gate.oauth.controller;

import com.brightsso.gate.oauth.LoginStep;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.oauth.service.WebAuthnService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.domain.User;
import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.data.PublicKeyCredentialCreationOptions;
import com.webauthn4j.data.PublicKeyCredentialRequestOptions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

@RestController
@Tag(name = "WebAuthn", description = "Passkey registration and authentication")
public class WebAuthnController {

    private final WebAuthnService webAuthnService;
    private final OAuth2AuthorizationService authorizationService;
    private final ObjectConverter objectConverter = new ObjectConverter();

    public WebAuthnController(WebAuthnService webAuthnService, OAuth2AuthorizationService authorizationService) {
        this.webAuthnService = webAuthnService;
        this.authorizationService = authorizationService;
    }

    @GetMapping(value = "/webauthn/register/options", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> registrationOptions(
            @RequestParam UUID userId,
            HttpSession session
    ) {
        PublicKeyCredentialCreationOptions options = webAuthnService.beginRegistration(userId, session);
        return objectConverter.getJsonConverter().readValue(
                objectConverter.getJsonConverter().writeValueAsString(options),
                Map.class
        );
    }

    @PostMapping(value = "/webauthn/register/finish", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> finishRegistration(
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request,
            HttpSession session
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        String nickname = payload.get("nickname") instanceof String value ? value : null;
        String responseJson = objectConverter.getJsonConverter().writeValueAsString(payload.get("credential"));
        webAuthnService.finishRegistration(session, responseJson, nickname, auditContext);
        return Map.of("status", "registered");
    }

    @PostMapping(value = "/webauthn/authenticate/options", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Begin passkey authentication")
    public Map<String, Object> authenticationOptions(
            @RequestBody Map<String, String> payload,
            HttpSession session
    ) {
        PublicKeyCredentialRequestOptions options = webAuthnService.beginAuthentication(payload.get("email"), session);
        return objectConverter.getJsonConverter().readValue(
                objectConverter.getJsonConverter().writeValueAsString(options),
                Map.class
        );
    }

    @PostMapping(value = "/webauthn/authenticate/finish", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> finishAuthentication(
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request,
            HttpSession session
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        String responseJson = objectConverter.getJsonConverter().writeValueAsString(payload.get("credential"));
        User user = webAuthnService.finishAuthentication(session, responseJson, auditContext);

        LoginStep step = authorizationService.completeAuthenticatedLogin(session, user, auditContext);
        if (step == LoginStep.MFA_REQUIRED) {
            return Map.of("redirect", "/login/mfa");
        }

        URI redirect = authorizationService.postLoginRedirect(session);
        return Map.of("redirect", redirect.toString());
    }
}
