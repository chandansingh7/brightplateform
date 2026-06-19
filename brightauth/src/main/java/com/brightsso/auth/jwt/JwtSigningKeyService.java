package com.brightsso.auth.jwt;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.config.JwtSigningAlgorithm;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.spec.RSAPrivateCrtKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

@Service
public class JwtSigningKeyService {

    private final AuthProperties properties;
    private final JwtSigningAlgorithm algorithm;
    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final Optional<JWKSet> publicJwkSet;

    public JwtSigningKeyService(AuthProperties properties) {
        properties.validate();
        this.properties = properties;
        this.algorithm = properties.getJwtSigningAlgorithm();

        if (algorithm == JwtSigningAlgorithm.RS256) {
            try {
                RSAKey rsaKey = loadRsaKey(properties);
                RSAPublicKey publicKey = rsaKey.toRSAPublicKey();
                JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new JWKSet(rsaKey));
                this.jwtEncoder = new NimbusJwtEncoder(jwkSource);
                this.jwtDecoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
                this.publicJwkSet = Optional.of(new JWKSet(rsaKey.toPublicJWK()));
            } catch (Exception ex) {
                throw new IllegalStateException("Unable to initialize RS256 JWT signing", ex);
            }
        } else {
            SecretKey secretKey = JwtService.buildSecretKey(properties.getJwtSecret());
            this.jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey.getEncoded()));
            this.jwtDecoder = NimbusJwtDecoder.withSecretKey(secretKey)
                    .macAlgorithm(MacAlgorithm.HS256)
                    .build();
            this.publicJwkSet = Optional.empty();
        }
    }

    public JwtEncoder jwtEncoder() {
        return jwtEncoder;
    }

    public JwtDecoder jwtDecoder() {
        return jwtDecoder;
    }

    public JwtSigningAlgorithm algorithm() {
        return algorithm;
    }

    public String keyId() {
        return properties.getJwtKeyId();
    }

    public Optional<JWKSet> publicJwkSet() {
        return publicJwkSet;
    }

    public Map<String, Object> publicJwksDocument() {
        return publicJwkSet
                .map(jwkSet -> jwkSet.toJSONObject(true))
                .orElseGet(() -> Map.of("keys", java.util.List.of()));
    }

    public MacAlgorithm macAlgorithm() {
        if (algorithm != JwtSigningAlgorithm.HS256) {
            throw new IllegalStateException("HS256 is not configured");
        }
        return MacAlgorithm.HS256;
    }

    public SignatureAlgorithm signatureAlgorithm() {
        if (algorithm != JwtSigningAlgorithm.RS256) {
            throw new IllegalStateException("RS256 is not configured");
        }
        return SignatureAlgorithm.RS256;
    }

    private static RSAKey loadRsaKey(AuthProperties properties) {
        String privatePem = properties.getJwtPrivateKeyPem();
        if (privatePem == null || privatePem.isBlank()) {
            throw new IllegalStateException("bright.plateform.jwt-private-key must be configured for RS256");
        }

        try {
            RSAPrivateKey privateKey = parsePrivateKeyPem(privatePem);
            RSAPublicKey publicKey = parsePublicKeyPem(properties.getJwtPublicKeyPem(), privateKey);

            return new RSAKey.Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(properties.getJwtKeyId())
                    .algorithm(JWSAlgorithm.RS256)
                    .build();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to load RSA JWT signing key", ex);
        }
    }

    private static RSAPrivateKey parsePrivateKeyPem(String pem) throws Exception {
        byte[] pkcs8 = decodePemBlock(pem);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        return (RSAPrivateKey) keyFactory.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    private static RSAPublicKey parsePublicKeyPem(String publicPem, RSAPrivateKey privateKey) throws Exception {
        if (publicPem != null && !publicPem.isBlank()) {
            byte[] x509 = decodePemBlock(publicPem);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(x509));
        }
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        RSAPrivateCrtKeySpec privateSpec = keyFactory.getKeySpec(privateKey, RSAPrivateCrtKeySpec.class);
        RSAPublicKeySpec publicSpec = new RSAPublicKeySpec(
                privateSpec.getModulus(),
                privateSpec.getPublicExponent()
        );
        return (RSAPublicKey) keyFactory.generatePublic(publicSpec);
    }

    private static byte[] decodePemBlock(String pem) {
        String normalized = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(normalized);
    }
}
