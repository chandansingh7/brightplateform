package com.brightsso.identity.federation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LdapProviderConfig(
        String url,
        String baseDn,
        String userSearchFilter,
        String bindDnEnv,
        String bindPasswordEnv,
        String emailAttribute,
        String displayNameAttribute
) {
    public LdapProviderConfig {
        if (userSearchFilter == null || userSearchFilter.isBlank()) {
            userSearchFilter = "(mail={0})";
        }
        if (emailAttribute == null || emailAttribute.isBlank()) {
            emailAttribute = "mail";
        }
        if (displayNameAttribute == null || displayNameAttribute.isBlank()) {
            displayNameAttribute = "cn";
        }
    }
}
