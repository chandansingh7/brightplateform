package com.brightsso.auth.mfa;

import com.brightsso.auth.config.AuthProperties;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecretEncryptorTest {

    @Test
    void encryptAndDecryptRoundTrip() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        properties.setMfaEncryptionKey("test-mfa-encryption-key-with-32-bytes-min!!");

        SecretEncryptor encryptor = new SecretEncryptor(properties);

        assertEquals("JBSWY3DPEHPK3PXP", encryptor.decrypt(encryptor.encrypt("JBSWY3DPEHPK3PXP")));
    }
}
