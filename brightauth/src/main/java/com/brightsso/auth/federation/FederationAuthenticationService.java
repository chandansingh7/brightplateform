package com.brightsso.auth.federation;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.User;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class FederationAuthenticationService {

    private final CredentialService credentialService;
    private final LdapAuthenticationService ldapAuthenticationService;

    public FederationAuthenticationService(
            CredentialService credentialService,
            LdapAuthenticationService ldapAuthenticationService
    ) {
        this.credentialService = credentialService;
        this.ldapAuthenticationService = ldapAuthenticationService;
    }

    public User authenticate(String email, String password) {
        return authenticate(DefaultTenant.ID, email, password);
    }

    public User authenticate(UUID tenantId, String email, String password) {
        UUID effectiveTenant = tenantId != null ? tenantId : DefaultTenant.ID;
        try {
            return credentialService.authenticate(effectiveTenant, email, password);
        } catch (InvalidCredentialsException localFailure) {
            try {
                return ldapAuthenticationService.authenticate(effectiveTenant, email, password);
            } catch (InvalidCredentialsException ldapFailure) {
                throw localFailure;
            }
        } catch (AuthException ex) {
            throw ex;
        }
    }
}
