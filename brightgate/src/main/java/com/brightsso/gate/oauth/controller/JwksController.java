package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.jwt.JwtSigningKeyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Tag(name = "OAuth2 / OIDC", description = "OpenID Connect provider endpoints")
public class JwksController {

    private final JwtSigningKeyService jwtSigningKeyService;

    public JwksController(JwtSigningKeyService jwtSigningKeyService) {
        this.jwtSigningKeyService = jwtSigningKeyService;
    }

    @GetMapping("/.well-known/jwks.json")
    @Operation(summary = "JSON Web Key Set", description = "Public keys for RS256 JWT validation.")
    public Map<String, Object> jwks() {
        return jwtSigningKeyService.publicJwksDocument();
    }
}
