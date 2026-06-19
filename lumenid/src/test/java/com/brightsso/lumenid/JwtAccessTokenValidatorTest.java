package com.brightsso.lumenid;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtAccessTokenValidatorTest {

    private static final String JWT_SECRET = "test-jwt-secret-with-at-least-32-characters-long";
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private JwtAccessTokenValidator validator;
    private MockWebServer jwksServer;

    @BeforeEach
    void setUp() throws Exception {
        validator = new JwtAccessTokenValidator(URI.create("http://localhost:8080"));
        jwksServer = new MockWebServer();
        jwksServer.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        jwksServer.shutdown();
    }

    @Test
    void validateAcceptsSignedAccessToken() throws Exception {
        String token = signToken(new JWTClaimsSet.Builder()
                .issuer("http://localhost:8080")
                .subject(USER_ID.toString())
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(900)))
                .claim(JwtAccessTokenValidator.EMAIL_CLAIM, "user@example.com")
                .claim(JwtAccessTokenValidator.TENANT_ID_CLAIM, TENANT_ID.toString()));

        AccessTokenClaims claims = validator.validate(token, JWT_SECRET);

        assertEquals(USER_ID, claims.userId());
        assertEquals("user@example.com", claims.email());
        assertEquals(TENANT_ID, claims.tenantId());
    }

    @Test
    void validateRejectsExpiredToken() throws Exception {
        String token = signToken(new JWTClaimsSet.Builder()
                .issuer("http://localhost:8080")
                .subject(USER_ID.toString())
                .issueTime(Date.from(Instant.now().minusSeconds(120)))
                .expirationTime(Date.from(Instant.now().minusSeconds(30)))
                .claim(JwtAccessTokenValidator.EMAIL_CLAIM, "user@example.com")
                .claim(JwtAccessTokenValidator.TENANT_ID_CLAIM, TENANT_ID.toString()));

        assertThrows(InvalidTokenException.class, () -> validator.validate(token, JWT_SECRET));
    }

    @Test
    void validateRejectsWrongIssuer() throws Exception {
        String token = signToken(new JWTClaimsSet.Builder()
                .issuer("http://evil.example")
                .subject(USER_ID.toString())
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(900)))
                .claim(JwtAccessTokenValidator.EMAIL_CLAIM, "user@example.com")
                .claim(JwtAccessTokenValidator.TENANT_ID_CLAIM, TENANT_ID.toString()));

        assertThrows(InvalidTokenException.class, () -> validator.validate(token, JWT_SECRET));
    }

    @Test
    void validateWithJwksAcceptsRs256AccessToken() throws Exception {
        RSAKey rsaKey = new RSAKeyGenerator(2048).keyID("brightgate-1").generate();
        jwksServer.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(new com.nimbusds.jose.jwk.JWKSet(rsaKey.toPublicJWK()).toString()));

        String token = signRs256Token(rsaKey, new JWTClaimsSet.Builder()
                .issuer("http://localhost:8080")
                .subject(USER_ID.toString())
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(900)))
                .claim(JwtAccessTokenValidator.EMAIL_CLAIM, "user@example.com")
                .claim(JwtAccessTokenValidator.TENANT_ID_CLAIM, TENANT_ID.toString()));

        AccessTokenClaims claims = validator.validateWithJwks(
                token, jwksServer.url("/.well-known/jwks.json").uri());

        assertEquals(USER_ID, claims.userId());
        assertEquals("user@example.com", claims.email());
        assertEquals(TENANT_ID, claims.tenantId());
    }

    private static String signToken(JWTClaimsSet.Builder builder) throws Exception {
        JWTClaimsSet claims = builder.build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(JwtAccessTokenValidator.decodeSecret(JWT_SECRET)));
        return jwt.serialize();
    }

    private static String signRs256Token(RSAKey rsaKey, JWTClaimsSet.Builder builder) throws Exception {
        JWTClaimsSet claims = builder.build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaKey.getKeyID()).build(),
                claims
        );
        jwt.sign(new RSASSASigner(rsaKey.toRSAPrivateKey()));
        return jwt.serialize();
    }
}
