package com.brightsso.identity.federation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.exception.InvalidClientException;

public final class IdentityProviderConfigParser {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private IdentityProviderConfigParser() {
    }

    public static OidcProviderConfig parseOidc(IdentityProvider provider) {
        requireType(provider, IdentityProviderType.OIDC);
        return read(provider.getConfigJson(), OidcProviderConfig.class);
    }

    public static SamlProviderConfig parseSaml(IdentityProvider provider) {
        requireType(provider, IdentityProviderType.SAML);
        return read(provider.getConfigJson(), SamlProviderConfig.class);
    }

    public static LdapProviderConfig parseLdap(IdentityProvider provider) {
        requireType(provider, IdentityProviderType.LDAP);
        return read(provider.getConfigJson(), LdapProviderConfig.class);
    }

    public static String write(Object config) {
        try {
            return OBJECT_MAPPER.writeValueAsString(config);
        } catch (JsonProcessingException ex) {
            throw new InvalidClientException("Unable to serialize identity provider config");
        }
    }

    private static void requireType(IdentityProvider provider, IdentityProviderType expected) {
        if (provider.getProviderType() != expected) {
            throw new InvalidClientException("Expected provider type " + expected);
        }
    }

    private static <T> T read(String json, Class<T> type) {
        try {
            return OBJECT_MAPPER.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new InvalidClientException("Invalid identity provider config JSON");
        }
    }
}
