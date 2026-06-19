package com.brightsso.auth.jwt;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.config.JwtSigningAlgorithm;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtSigningKeyServiceTest {

    @Test
    void hs256ConfigurationHasEmptyJwksDocument() {
        JwtSigningKeyService service = new JwtSigningKeyService(hs256Properties());

        assertTrue(service.publicJwkSet().isEmpty());
        assertTrue(((List<?>) service.publicJwksDocument().get("keys")).isEmpty());
    }

    @Test
    void rs256ConfigurationPublishesJwks() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        byte[] privateKey = generator.generateKeyPair().getPrivate().getEncoded();

        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSigningAlgorithm(JwtSigningAlgorithm.RS256);
        properties.setJwtPrivateKeyPem(toPkcs8Pem(privateKey));
        properties.setJwtKeyId("test-key");

        JwtSigningKeyService service = new JwtSigningKeyService(properties);

        assertFalse(service.publicJwkSet().isEmpty());
        assertFalse(((List<?>) service.publicJwksDocument().get("keys")).isEmpty());
    }

    private static AuthProperties hs256Properties() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setJwtSecret("test-jwt-secret-with-at-least-32-characters-long");
        properties.setAccessTokenTtl(Duration.ofMinutes(15));
        return properties;
    }

    private static String toPkcs8Pem(byte[] pkcs8) {
        String encoded = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(pkcs8);
        return "-----BEGIN PRIVATE KEY-----\n" + encoded + "\n-----END PRIVATE KEY-----";
    }
}
