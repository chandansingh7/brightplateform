package com.brightsso.auth.oauth;

import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.exception.InvalidClientException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientAssertionServiceTest {

    private static final URI TOKEN_ENDPOINT = URI.create("http://localhost:8080/oauth2/token");

    private ClientAssertionService service;
    private KeyPair keyPair;
    private ClientApplication client;

    @BeforeEach
    void setUp() throws Exception {
        service = new ClientAssertionService();
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();

        client = new ClientApplication("m2m-client", "M2M Client");
        client.setClientPublicKeyPem(toPublicKeyPem(keyPair.getPublic().getEncoded()));
    }

    @Test
    void validateAcceptsSignedClientAssertion() throws Exception {
        String assertion = signAssertion("m2m-client", TOKEN_ENDPOINT, keyPair);

        assertDoesNotThrow(() -> service.validate(
                client,
                ClientAssertionService.JWT_BEARER_ASSERTION_TYPE,
                assertion,
                TOKEN_ENDPOINT
        ));
    }

    @Test
    void validateRejectsWrongAudience() throws Exception {
        String assertion = signAssertion("m2m-client", URI.create("http://evil.example/token"), keyPair);

        assertThrows(InvalidClientException.class, () -> service.validate(
                client,
                ClientAssertionService.JWT_BEARER_ASSERTION_TYPE,
                assertion,
                TOKEN_ENDPOINT
        ));
    }

    @Test
    void validateRejectsClientWithoutPublicKey() throws Exception {
        client.setClientPublicKeyPem(null);
        String assertion = signAssertion("m2m-client", TOKEN_ENDPOINT, keyPair);

        assertThrows(InvalidClientException.class, () -> service.validate(
                client,
                ClientAssertionService.JWT_BEARER_ASSERTION_TYPE,
                assertion,
                TOKEN_ENDPOINT
        ));
    }

    private static String signAssertion(String clientId, URI audience, KeyPair keyPair) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(clientId)
                .subject(clientId)
                .audience(audience.toString())
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner((RSAPrivateKey) keyPair.getPrivate()));
        return jwt.serialize();
    }

    private static String toPublicKeyPem(byte[] x509) {
        String encoded = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(x509);
        return "-----BEGIN PUBLIC KEY-----\n" + encoded + "\n-----END PUBLIC KEY-----";
    }
}
