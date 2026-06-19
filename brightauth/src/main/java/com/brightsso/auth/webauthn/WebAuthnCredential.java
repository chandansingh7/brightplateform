package com.brightsso.auth.webauthn;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webauthn_credentials")
public class WebAuthnCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "credential_id", nullable = false, length = 512, unique = true)
    private String credentialId;

    @Column(name = "attestation_object", nullable = false, columnDefinition = "TEXT")
    private String attestationObjectBase64;

    @Column(name = "client_data_json", nullable = false, columnDefinition = "TEXT")
    private String clientDataJsonBase64;

    @Column(name = "transports", length = 255)
    private String transports;

    @Column(name = "signature_count", nullable = false)
    private long signatureCount;

    @Column(name = "nickname")
    private String nickname;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    protected WebAuthnCredential() {
    }

    public WebAuthnCredential(
            UUID userId,
            String credentialId,
            String attestationObjectBase64,
            String clientDataJsonBase64,
            String transports,
            long signatureCount,
            String nickname
    ) {
        this.userId = userId;
        this.credentialId = credentialId;
        this.attestationObjectBase64 = attestationObjectBase64;
        this.clientDataJsonBase64 = clientDataJsonBase64;
        this.transports = transports;
        this.signatureCount = signatureCount;
        this.nickname = nickname;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getCredentialId() {
        return credentialId;
    }

    public String getAttestationObjectBase64() {
        return attestationObjectBase64;
    }

    public String getClientDataJsonBase64() {
        return clientDataJsonBase64;
    }

    public String getTransports() {
        return transports;
    }

    public long getSignatureCount() {
        return signatureCount;
    }

    public String getNickname() {
        return nickname;
    }

    public void setSignatureCount(long signatureCount) {
        this.signatureCount = signatureCount;
    }

    public void setLastUsedAt(Instant lastUsedAt) {
        this.lastUsedAt = lastUsedAt;
    }
}
