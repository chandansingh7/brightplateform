package com.brightsso.gate.scim;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.UUID;

@ConfigurationProperties(prefix = "bright.gate.scim")
public class ScimProperties {

    private boolean enabled = true;
    private String bearerToken = "";
    private UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000001");

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean hasGlobalToken() {
        return bearerToken != null && !bearerToken.isBlank();
    }

    public String getBearerToken() {
        return bearerToken;
    }

    public void setBearerToken(String bearerToken) {
        this.bearerToken = bearerToken;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }
}
