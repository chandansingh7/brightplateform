package com.brightsso.identity.federation;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class IdentityProviderConfigParserTest {

    @Test
    void parseOidcConfig() {
        String json = """
                {
                  "issuer": "https://accounts.google.com",
                  "clientId": "client-id",
                  "clientSecretEnv": "GOOGLE_CLIENT_SECRET",
                  "scopes": ["openid", "email"]
                }
                """;

        OidcProviderConfig config = IdentityProviderConfigParser.parseOidc(provider(IdentityProviderType.OIDC, json));

        assertEquals("https://accounts.google.com", config.issuer());
        assertEquals("client-id", config.clientId());
        assertEquals("GOOGLE_CLIENT_SECRET", config.clientSecretEnv());
        assertEquals(List.of("openid", "email"), config.scopes());
    }

    @Test
    void parseSamlConfig() {
        String json = """
                {
                  "entityId": "https://idp.example.com",
                  "ssoUrl": "https://idp.example.com/sso",
                  "certificatePem": "-----BEGIN CERTIFICATE-----\\nMIIB\\n-----END CERTIFICATE-----"
                }
                """;

        SamlProviderConfig config = IdentityProviderConfigParser.parseSaml(provider(IdentityProviderType.SAML, json));

        assertEquals("https://idp.example.com", config.entityId());
        assertEquals("https://idp.example.com/sso", config.ssoUrl());
        assertNotNull(config.certificatePem());
    }

    @Test
    void parseLdapConfigUsesDefaults() {
        String json = """
                {
                  "url": "ldap://ad.example.com:389",
                  "baseDn": "dc=example,dc=com",
                  "bindDnEnv": "LDAP_BIND_DN",
                  "bindPasswordEnv": "LDAP_BIND_PASSWORD"
                }
                """;

        LdapProviderConfig config = IdentityProviderConfigParser.parseLdap(provider(IdentityProviderType.LDAP, json));

        assertEquals("ldap://ad.example.com:389", config.url());
        assertEquals("(mail={0})", config.userSearchFilter());
        assertEquals("mail", config.emailAttribute());
        assertEquals("cn", config.displayNameAttribute());
    }

    private static IdentityProvider provider(IdentityProviderType type, String configJson) {
        return new IdentityProvider(null, "test", type, configJson);
    }
}
