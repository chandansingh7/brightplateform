package com.brightsso.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "api_scopes",
        uniqueConstraints = @UniqueConstraint(name = "uk_api_scopes_tenant_name", columnNames = {"tenant_id", "scope_name"})
)
public class ApiScope extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "scope_name", nullable = false, length = 100)
    private String scopeName;

    @Column(name = "description", length = 500)
    private String description;

    protected ApiScope() {
    }

    public ApiScope(Tenant tenant, String scopeName, String description) {
        this.tenant = tenant;
        this.scopeName = scopeName;
        this.description = description;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public String getScopeName() {
        return scopeName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
