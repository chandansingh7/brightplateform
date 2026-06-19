package com.brightsso.identity.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "identity_providers")
public class IdentityProvider extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_type", nullable = false, length = 50)
    private IdentityProviderType providerType;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "config_json", nullable = false, columnDefinition = "TEXT")
    private String configJson;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "identity_provider_email_domains",
            joinColumns = @JoinColumn(name = "identity_provider_id")
    )
    @Column(name = "domain", nullable = false, length = 255)
    private Set<String> emailDomains = new HashSet<>();

    protected IdentityProvider() {
    }

    public IdentityProvider(Tenant tenant, String name, IdentityProviderType providerType, String configJson) {
        this.tenant = tenant;
        this.name = name;
        this.providerType = providerType;
        this.configJson = configJson;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public String getName() {
        return name;
    }

    public IdentityProviderType getProviderType() {
        return providerType;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public Set<String> getEmailDomains() {
        return emailDomains;
    }

    public void replaceEmailDomains(Set<String> domains) {
        emailDomains.clear();
        if (domains != null) {
            emailDomains.addAll(domains);
        }
    }
}
