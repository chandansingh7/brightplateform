package com.brightsso.auth.oauth;

import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.exception.InvalidClientException;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

@Service
public class ClientAssertionService {

    public static final String JWT_BEARER_ASSERTION_TYPE =
            "urn:ietf:params:oauth:client-assertion-type:jwt-bearer";

    public void validate(
            ClientApplication client,
            String clientAssertionType,
            String clientAssertion,
            URI tokenEndpoint
    ) {
        if (client.getClientPublicKeyPem() == null || client.getClientPublicKeyPem().isBlank()) {
            throw new InvalidClientException("Client is not configured for private_key_jwt");
        }
        if (clientAssertion == null || clientAssertion.isBlank()) {
            throw new InvalidClientException("client_assertion is required");
        }
        if (!JWT_BEARER_ASSERTION_TYPE.equals(clientAssertionType)) {
            throw new InvalidClientException("Unsupported client_assertion_type");
        }

        try {
            SignedJWT jwt = SignedJWT.parse(clientAssertion);
            RSAPublicKey publicKey = parsePublicKeyPem(client.getClientPublicKeyPem());
            if (!jwt.verify(new RSASSAVerifier(publicKey))) {
                throw new InvalidClientException("Client assertion signature is invalid");
            }

            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            validateSubject(client.getClientId(), claims);
            validateAudience(tokenEndpoint, claims);
            validateExpiry(claims);
        } catch (ParseException | JOSEException ex) {
            throw new InvalidClientException("Client assertion is malformed or invalid");
        }
    }

    private static void validateSubject(String clientId, JWTClaimsSet claims) throws ParseException {
        String issuer = claims.getIssuer();
        String subject = claims.getSubject();
        if (!clientId.equals(issuer) || !clientId.equals(subject)) {
            throw new InvalidClientException("Client assertion iss/sub must match client_id");
        }
    }

    private static void validateAudience(URI tokenEndpoint, JWTClaimsSet claims) throws ParseException {
        List<String> audience = claims.getAudience();
        String expected = tokenEndpoint.toString();
        if (audience == null || audience.stream().noneMatch(expected::equals)) {
            throw new InvalidClientException("Client assertion audience must match token endpoint");
        }
    }

    private static void validateExpiry(JWTClaimsSet claims) {
        Instant expiresAt = claims.getExpirationTime() != null
                ? claims.getExpirationTime().toInstant()
                : null;
        if (expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            throw new InvalidClientException("Client assertion has expired");
        }
    }

    static RSAPublicKey parsePublicKeyPem(String pem) {
        try {
            String normalized = pem
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");
            byte[] x509 = Base64.getDecoder().decode(normalized);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(x509));
        } catch (Exception ex) {
            throw new InvalidClientException("Client public key is invalid");
        }
    }
}
