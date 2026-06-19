package com.brightsso.identity.security;

import com.brightsso.identity.exception.InvalidClientException;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class ClientPublicKeyValidator {

    private ClientPublicKeyValidator() {
    }

    public static String normalizeAndValidate(String pem) {
        if (pem == null || pem.isBlank()) {
            return null;
        }
        String trimmed = pem.trim();
        parsePublicKeyPem(trimmed);
        return trimmed;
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
            throw new InvalidClientException("Client public key must be a valid RSA PEM (BEGIN PUBLIC KEY)");
        }
    }
}
