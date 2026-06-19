package com.brightsso.auth.federation;

import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.federation.LdapProviderConfig;
import com.brightsso.identity.service.ExternalIdentityProvisioningService;
import com.brightsso.identity.service.IdentityProviderService;
import com.brightsso.identity.service.UserService;
import com.unboundid.ldap.sdk.BindResult;
import com.unboundid.ldap.sdk.LDAPConnection;
import com.unboundid.ldap.sdk.LDAPException;
import com.unboundid.ldap.sdk.LDAPURL;
import com.unboundid.ldap.sdk.ResultCode;
import com.unboundid.ldap.sdk.SearchRequest;
import com.unboundid.ldap.sdk.SearchResult;
import com.unboundid.ldap.sdk.SearchResultEntry;
import com.unboundid.ldap.sdk.SearchScope;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class LdapAuthenticationService {

    private final IdentityProviderService identityProviderService;
    private final ExternalIdentityProvisioningService provisioningService;

    public LdapAuthenticationService(
            IdentityProviderService identityProviderService,
            ExternalIdentityProvisioningService provisioningService
    ) {
        this.identityProviderService = identityProviderService;
        this.provisioningService = provisioningService;
    }

    public User authenticate(UUID tenantId, String email, String password) {
        String normalizedEmail = UserService.normalizeEmail(email);
        List<IdentityProvider> providers = identityProviderService.listEnabledByTenant(tenantId).stream()
                .filter(provider -> provider.getProviderType() == IdentityProviderType.LDAP)
                .toList();

        InvalidCredentialsException lastFailure = new InvalidCredentialsException();
        for (IdentityProvider provider : providers) {
            try {
                return authenticateAgainstProvider(provider, normalizedEmail, password);
            } catch (InvalidCredentialsException ex) {
                lastFailure = ex;
            }
        }
        throw lastFailure;
    }

    private User authenticateAgainstProvider(IdentityProvider provider, String email, String password) {
        LdapProviderConfig config = identityProviderService.ldapConfig(provider);
        String bindDn = resolveEnv(config.bindDnEnv());
        String bindPassword = resolveEnv(config.bindPasswordEnv());
        String filter = config.userSearchFilter().replace("{0}", escapeFilterValue(email));

        try {
            LDAPURL ldapUrl = new LDAPURL(config.url());
            try (LDAPConnection connection = new LDAPConnection(ldapUrl.getHost(), ldapUrl.getPort())) {
            if (bindDn != null && bindPassword != null) {
                connection.bind(bindDn, bindPassword);
            }

            SearchResult result = connection.search(new SearchRequest(
                    config.baseDn(),
                    SearchScope.SUB,
                    filter
            ));
            if (result.getEntryCount() != 1) {
                throw new InvalidCredentialsException();
            }

            SearchResultEntry entry = result.getSearchEntries().get(0);
            BindResult bindResult = connection.bind(entry.getDN(), password);
            if (bindResult.getResultCode() != ResultCode.SUCCESS) {
                throw new InvalidCredentialsException();
            }

            String externalSubject = entry.getDN();
            String resolvedEmail = entry.getAttributeValue(config.emailAttribute());
            String displayName = entry.getAttributeValue(config.displayNameAttribute());
            if (resolvedEmail == null || resolvedEmail.isBlank()) {
                resolvedEmail = email;
            }
            return provisioningService.resolveExternalUser(provider, externalSubject, resolvedEmail, displayName);
            }
        } catch (InvalidCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidCredentialsException();
        }
    }

    private static String resolveEnv(String envName) {
        if (envName == null || envName.isBlank()) {
            return null;
        }
        return System.getenv(envName);
    }

    private static String escapeFilterValue(String value) {
        return value
                .replace("\\", "\\5c")
                .replace("*", "\\2a")
                .replace("(", "\\28")
                .replace(")", "\\29")
                .replace("\0", "\\00");
    }
}
