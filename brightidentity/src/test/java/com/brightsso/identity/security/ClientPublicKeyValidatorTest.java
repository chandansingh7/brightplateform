package com.brightsso.identity.security;

import com.brightsso.identity.exception.InvalidClientException;
import org.junit.jupiter.api.Test;

import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientPublicKeyValidatorTest {

    @Test
    void normalizeAndValidateAcceptsRsaPublicKeyPem() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        byte[] x509 = generator.generateKeyPair().getPublic().getEncoded();
        String pem = toPublicKeyPem(x509);

        String normalized = ClientPublicKeyValidator.normalizeAndValidate(pem);

        assertNotNull(normalized);
    }

    @Test
    void normalizeAndValidateReturnsNullForBlank() {
        assertNull(ClientPublicKeyValidator.normalizeAndValidate(null));
        assertNull(ClientPublicKeyValidator.normalizeAndValidate("  "));
    }

    @Test
    void normalizeAndValidateRejectsInvalidPem() {
        assertThrows(InvalidClientException.class, () ->
                ClientPublicKeyValidator.normalizeAndValidate("not-a-key"));
    }

    private static String toPublicKeyPem(byte[] x509) {
        String encoded = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(x509);
        return "-----BEGIN PUBLIC KEY-----\n" + encoded + "\n-----END PUBLIC KEY-----";
    }
}
