package com.brightsso.identity.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "client_applications",
        uniqueConstraints = @UniqueConstraint(name = "uk_clients_client_id", columnNames = "client_id")
)
public class ClientApplication extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    @Column(name = "client_id", nullable = false, length = 100)
    private String clientId;

    @Column(name = "client_secret_hash", length = 255)
    private String clientSecretHash;

    @Column(name = "client_public_key_pem", columnDefinition = "TEXT")
    private String clientPublicKeyPem;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "client_redirect_uris",
            joinColumns = @JoinColumn(name = "client_application_id")
    )
    @Column(name = "redirect_uri", nullable = false, length = 2048)
    private Set<String> redirectUris = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "client_scopes",
            joinColumns = @JoinColumn(name = "client_application_id")
    )
    @Column(name = "scope", nullable = false, length = 100)
    private Set<String> scopes = new HashSet<>();

    @Column(name = "confidential", nullable = false)
    private boolean confidential = true;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "pkce_required", nullable = false)
    private boolean pkceRequired = true;

    protected ClientApplication() {
    }

    public ClientApplication(String clientId, String name) {
        this.clientId = clientId;
        this.name = name;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public String getClientId() {
        return clientId;
    }

    public String getClientSecretHash() {
        return clientSecretHash;
    }

    public String getClientPublicKeyPem() {
        return clientPublicKeyPem;
    }

    public String getName() {
        return name;
    }

    public Set<String> getRedirectUris() {
        return redirectUris;
    }

    public Set<String> getScopes() {
        return scopes;
    }

    public boolean isConfidential() {
        return confidential;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isPkceRequired() {
        return pkceRequired;
    }

    public boolean isPublicKeyConfigured() {
        return clientPublicKeyPem != null && !clientPublicKeyPem.isBlank();
    }

    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
    }

    public void setClientSecretHash(String clientSecretHash) {
        this.clientSecretHash = clientSecretHash;
    }

    public void setClientPublicKeyPem(String clientPublicKeyPem) {
        this.clientPublicKeyPem = clientPublicKeyPem;
    }

    public void addRedirectUri(String redirectUri) {
        redirectUris.add(redirectUri);
    }

    public void addScope(String scope) {
        scopes.add(scope);
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setConfidential(boolean confidential) {
        this.confidential = confidential;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setPkceRequired(boolean pkceRequired) {
        this.pkceRequired = pkceRequired;
    }

    public void replaceRedirectUris(Set<String> redirectUris) {
        this.redirectUris.clear();
        this.redirectUris.addAll(redirectUris);
    }

    public void replaceScopes(Set<String> scopes) {
        this.scopes.clear();
        this.scopes.addAll(scopes);
    }
}
