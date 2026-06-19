package com.brightsso.lumenid;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

public class JwtAccessTokenValidator {

    static final String EMAIL_CLAIM = "email";
    static final String TENANT_ID_CLAIM = "tenant_id";

    private final URI issuer;

    public JwtAccessTokenValidator(URI issuer) {
        this.issuer = issuer;
    }

    public AccessTokenClaims validate(String accessToken, String jwtSecret) {
        try {
            SignedJWT jwt = SignedJWT.parse(accessToken);
            MACVerifier verifier = new MACVerifier(decodeSecret(jwtSecret));

            if (!jwt.verify(verifier)) {
                throw new InvalidTokenException("Access token signature is invalid");
            }

            return parseClaims(jwt);
        } catch (ParseException | JOSEException ex) {
            throw new InvalidTokenException("Access token is malformed or invalid", ex);
        }
    }

    public AccessTokenClaims validateWithJwks(String accessToken, URI jwksUri) {
        try {
            SignedJWT jwt = SignedJWT.parse(accessToken);
            JWKSet jwkSet = JWKSet.load(jwksUri.toURL());
            RSAKey rsaKey = resolveSigningKey(jwkSet, jwt.getHeader().getKeyID());
            if (!jwt.verify(new RSASSAVerifier(rsaKey))) {
                throw new InvalidTokenException("Access token signature is invalid");
            }

            return parseClaims(jwt);
        } catch (ParseException | JOSEException | IOException ex) {
            throw new InvalidTokenException("Access token is malformed or invalid", ex);
        }
    }

    private AccessTokenClaims parseClaims(SignedJWT jwt) throws ParseException {
        JWTClaimsSet claims = jwt.getJWTClaimsSet();
        validateIssuer(claims);
        validateExpiry(claims);

        String subject = claims.getSubject();
        String email = claims.getStringClaim(EMAIL_CLAIM);
        String tenantId = claims.getStringClaim(TENANT_ID_CLAIM);
        Date issuedAt = claims.getIssueTime();
        Date expiresAt = claims.getExpirationTime();

        if (subject == null || email == null || tenantId == null || issuedAt == null || expiresAt == null) {
            throw new InvalidTokenException("Access token is missing required claims");
        }

        return new AccessTokenClaims(
                UUID.fromString(subject),
                email,
                UUID.fromString(tenantId),
                issuedAt.toInstant(),
                expiresAt.toInstant()
        );
    }

    static RSAKey resolveSigningKey(JWKSet jwkSet, String keyId) throws ParseException {
        if (keyId != null && jwkSet.getKeyByKeyId(keyId) instanceof RSAKey keyed) {
            return keyed;
        }
        if (jwkSet.getKeys().size() == 1 && jwkSet.getKeys().get(0) instanceof RSAKey single) {
            return single;
        }
        throw new InvalidTokenException("No matching JWK found for access token");
    }

    private void validateIssuer(JWTClaimsSet claims) throws ParseException {
        String tokenIssuer = claims.getIssuer();
        if (tokenIssuer == null || !issuer.toString().equals(tokenIssuer)) {
            throw new InvalidTokenException("Access token issuer does not match configured issuer");
        }
    }

    private void validateExpiry(JWTClaimsSet claims) {
        Date expiresAt = claims.getExpirationTime();
        if (expiresAt == null || !expiresAt.toInstant().isAfter(Instant.now())) {
            throw new InvalidTokenException("Access token has expired");
        }
    }

    static byte[] decodeSecret(String configuredSecret) {
        String trimmed = configuredSecret.trim();
        try {
            byte[] decoded = Base64.getDecoder().decode(trimmed);
            if (decoded.length > 0) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // Fall back to UTF-8 bytes for non-base64 secrets in local dev.
        }
        return trimmed.getBytes(StandardCharsets.UTF_8);
    }
}
