package com.brightsso.auth.config;

import com.brightsso.auth.config.JwtSigningAlgorithm;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

@ConfigurationProperties(prefix = "bright.plateform")
public class AuthProperties {

    private URI issuer = URI.create("http://localhost:8080");
    private String jwtSecret = "";
    private JwtSigningAlgorithm jwtSigningAlgorithm = JwtSigningAlgorithm.HS256;
    private String jwtPrivateKeyPem = "";
    private String jwtPublicKeyPem = "";
    private String jwtKeyId = "brightgate-1";
    private Duration accessTokenTtl = Duration.ofMinutes(15);
    private Duration refreshTokenTtl = Duration.ofDays(7);
    private Duration authorizationCodeTtl = Duration.ofMinutes(5);
    private int maxFailedLoginAttempts = 5;
    private String mfaEncryptionKey = "";
    private Duration passwordResetTokenTtl = Duration.ofHours(1);
    private Duration emailVerificationTokenTtl = Duration.ofDays(1);

    public URI getIssuer() {
        return issuer;
    }

    public void setIssuer(URI issuer) {
        this.issuer = issuer;
    }

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public JwtSigningAlgorithm getJwtSigningAlgorithm() {
        return jwtSigningAlgorithm;
    }

    public void setJwtSigningAlgorithm(JwtSigningAlgorithm jwtSigningAlgorithm) {
        this.jwtSigningAlgorithm = jwtSigningAlgorithm != null ? jwtSigningAlgorithm : JwtSigningAlgorithm.HS256;
    }

    public void setJwtSigningAlgorithm(String jwtSigningAlgorithm) {
        this.jwtSigningAlgorithm = JwtSigningAlgorithm.from(jwtSigningAlgorithm);
    }

    public String getJwtPrivateKeyPem() {
        return jwtPrivateKeyPem;
    }

    public void setJwtPrivateKeyPem(String jwtPrivateKeyPem) {
        this.jwtPrivateKeyPem = jwtPrivateKeyPem;
    }

    public String getJwtPublicKeyPem() {
        return jwtPublicKeyPem;
    }

    public void setJwtPublicKeyPem(String jwtPublicKeyPem) {
        this.jwtPublicKeyPem = jwtPublicKeyPem;
    }

    public String getJwtKeyId() {
        return jwtKeyId;
    }

    public void setJwtKeyId(String jwtKeyId) {
        this.jwtKeyId = jwtKeyId != null && !jwtKeyId.isBlank() ? jwtKeyId : "brightgate-1";
    }

    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    public void setAccessTokenTtl(Duration accessTokenTtl) {
        this.accessTokenTtl = accessTokenTtl;
    }

    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    public void setRefreshTokenTtl(Duration refreshTokenTtl) {
        this.refreshTokenTtl = refreshTokenTtl;
    }

    public Duration getAuthorizationCodeTtl() {
        return authorizationCodeTtl;
    }

    public void setAuthorizationCodeTtl(Duration authorizationCodeTtl) {
        this.authorizationCodeTtl = authorizationCodeTtl;
    }

    public int getMaxFailedLoginAttempts() {
        return maxFailedLoginAttempts;
    }

    public void setMaxFailedLoginAttempts(int maxFailedLoginAttempts) {
        this.maxFailedLoginAttempts = maxFailedLoginAttempts;
    }

    public String getMfaEncryptionKey() {
        return mfaEncryptionKey;
    }

    public void setMfaEncryptionKey(String mfaEncryptionKey) {
        this.mfaEncryptionKey = mfaEncryptionKey;
    }

    public Duration getPasswordResetTokenTtl() {
        return passwordResetTokenTtl;
    }

    public void setPasswordResetTokenTtl(Duration passwordResetTokenTtl) {
        this.passwordResetTokenTtl = passwordResetTokenTtl;
    }

    public Duration getEmailVerificationTokenTtl() {
        return emailVerificationTokenTtl;
    }

    public void setEmailVerificationTokenTtl(Duration emailVerificationTokenTtl) {
        this.emailVerificationTokenTtl = emailVerificationTokenTtl;
    }

    public void validate() {
        if (issuer == null) {
            throw new IllegalStateException("bright.plateform.issuer must be configured");
        }
        if (jwtSigningAlgorithm == JwtSigningAlgorithm.RS256) {
            if (jwtPrivateKeyPem == null || jwtPrivateKeyPem.isBlank()) {
                throw new IllegalStateException("bright.plateform.jwt-private-key must be configured for RS256");
            }
            return;
        }
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("bright.plateform.jwt-secret must be configured for HS256");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        AuthProperties that = (AuthProperties) other;
        return maxFailedLoginAttempts == that.maxFailedLoginAttempts
                && Objects.equals(issuer, that.issuer)
                && Objects.equals(jwtSecret, that.jwtSecret)
                && Objects.equals(accessTokenTtl, that.accessTokenTtl)
                && Objects.equals(refreshTokenTtl, that.refreshTokenTtl)
                && Objects.equals(authorizationCodeTtl, that.authorizationCodeTtl);
    }

    @Override
    public int hashCode() {
        return Objects.hash(issuer, jwtSecret, accessTokenTtl, refreshTokenTtl, authorizationCodeTtl, maxFailedLoginAttempts);
    }
}
