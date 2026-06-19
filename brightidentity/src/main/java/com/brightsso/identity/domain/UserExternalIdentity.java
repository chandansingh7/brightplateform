package com.brightsso.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "user_external_identities",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_external_identity",
                columnNames = {"identity_provider_id", "external_subject"}
        )
)
public class UserExternalIdentity {

    @jakarta.persistence.Id
    @jakarta.persistence.GeneratedValue(strategy = jakarta.persistence.GenerationType.UUID)
    private java.util.UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "identity_provider_id", nullable = false)
    private IdentityProvider identityProvider;

    @Column(name = "external_subject", nullable = false, length = 512)
    private String externalSubject;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected UserExternalIdentity() {
    }

    public UserExternalIdentity(User user, IdentityProvider identityProvider, String externalSubject) {
        this.user = user;
        this.identityProvider = identityProvider;
        this.externalSubject = externalSubject;
    }

    public java.util.UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public IdentityProvider getIdentityProvider() {
        return identityProvider;
    }

    public String getExternalSubject() {
        return externalSubject;
    }
}
