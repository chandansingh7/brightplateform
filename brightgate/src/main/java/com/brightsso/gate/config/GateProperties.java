package com.brightsso.gate.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bright.gate")
public class GateProperties {

    private String adminApiKey = "";
    private boolean portalEnabled = true;
    private String portalAdminEmail = "";
    private String portalAdminPassword = "";
    private int loginRateLimitPerMinute = 20;
    private int tokenRateLimitPerMinute = 60;
    private boolean redisEnabled = false;
    private String redisHost = "localhost";
    private int redisPort = 6379;

    public String getAdminApiKey() {
        return adminApiKey;
    }

    public void setAdminApiKey(String adminApiKey) {
        this.adminApiKey = adminApiKey;
    }

    public boolean isPortalEnabled() {
        return portalEnabled;
    }

    public void setPortalEnabled(boolean portalEnabled) {
        this.portalEnabled = portalEnabled;
    }

    public String getPortalAdminEmail() {
        return portalAdminEmail;
    }

    public void setPortalAdminEmail(String portalAdminEmail) {
        this.portalAdminEmail = portalAdminEmail;
    }

    public String getPortalAdminPassword() {
        return portalAdminPassword;
    }

    public void setPortalAdminPassword(String portalAdminPassword) {
        this.portalAdminPassword = portalAdminPassword;
    }

    public boolean isAdminApiKeyConfigured() {
        return adminApiKey != null && !adminApiKey.isBlank();
    }

    public boolean isPortalBootstrapConfigured() {
        return portalAdminEmail != null
                && !portalAdminEmail.isBlank()
                && portalAdminPassword != null
                && !portalAdminPassword.isBlank();
    }

    public int getLoginRateLimitPerMinute() {
        return loginRateLimitPerMinute;
    }

    public void setLoginRateLimitPerMinute(int loginRateLimitPerMinute) {
        this.loginRateLimitPerMinute = loginRateLimitPerMinute;
    }

    public int getTokenRateLimitPerMinute() {
        return tokenRateLimitPerMinute;
    }

    public void setTokenRateLimitPerMinute(int tokenRateLimitPerMinute) {
        this.tokenRateLimitPerMinute = tokenRateLimitPerMinute;
    }

    public boolean isRedisEnabled() {
        return redisEnabled;
    }

    public void setRedisEnabled(boolean redisEnabled) {
        this.redisEnabled = redisEnabled;
    }

    public String getRedisHost() {
        return redisHost;
    }

    public void setRedisHost(String redisHost) {
        this.redisHost = redisHost;
    }

    public int getRedisPort() {
        return redisPort;
    }

    public void setRedisPort(int redisPort) {
        this.redisPort = redisPort;
    }

    public boolean isAdminEnabled() {
        return isPortalEnabled();
    }
}
