package com.brightsso.auth.mfa;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.AuthException;
import org.springframework.beans.factory.annotation.Autowired;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Service;

@Service
public class SecretEncryptor {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int IV_LENGTH_BYTES = 12;

    private final byte[] keyBytes;

    @Autowired
    public SecretEncryptor(AuthProperties properties) {
        this.keyBytes = resolveKeyBytes(properties);
    }

    SecretEncryptor(byte[] keyBytes) {
        this.keyBytes = keyBytes;
    }

    public String encrypt(String plaintext) {
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            SecureRandom secureRandom = new SecureRandom();
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception ex) {
            throw new AuthException("Failed to encrypt secret");
        }
    }

    public String decrypt(String encrypted) {
        try {
            byte[] payload = Base64.getDecoder().decode(encrypted);
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] iv = new byte[IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new AuthException("Failed to decrypt secret");
        }
    }

    static byte[] resolveKeyBytes(AuthProperties properties) {
        String configured = properties.getMfaEncryptionKey();
        if (configured == null || configured.isBlank()) {
            throw new IllegalStateException("bright.plateform.mfa-encryption-key must be configured");
        }
        byte[] decoded = decodeSecret(configured);
        if (decoded.length < 32) {
            throw new IllegalArgumentException("MFA encryption key must be at least 256 bits after decoding");
        }
        byte[] key = new byte[32];
        System.arraycopy(decoded, 0, key, 0, 32);
        return key;
    }

    private static byte[] decodeSecret(String configuredSecret) {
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
