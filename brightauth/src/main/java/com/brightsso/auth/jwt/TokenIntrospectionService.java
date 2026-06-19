package com.brightsso.auth.jwt;

import com.brightsso.auth.exception.InvalidTokenException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

@Service
public class TokenIntrospectionService {

    private final JwtSigningKeyService jwtSigningKeyService;

    public TokenIntrospectionService(JwtSigningKeyService jwtSigningKeyService) {
        this.jwtSigningKeyService = jwtSigningKeyService;
    }

    public ParsedToken introspect(String token) {
        if (token == null || token.isBlank()) {
            return ParsedToken.inactive();
        }

        try {
            Jwt jwt = jwtSigningKeyService.jwtDecoder().decode(token.trim());
            return ParsedToken.fromJwt(jwt);
        } catch (JwtException ex) {
            return ParsedToken.inactive();
        }
    }

    public ParsedToken requireActiveUserToken(String token) {
        ParsedToken parsed = introspect(token);
        if (!parsed.active()) {
            throw new InvalidTokenException("Invalid or expired access token");
        }
        if (parsed.userId().isEmpty()) {
            throw new InvalidTokenException("Access token is not a user token");
        }
        if (parsed.tenantId().isEmpty()) {
            throw new InvalidTokenException("Access token is missing required claims");
        }
        return parsed;
    }
}
