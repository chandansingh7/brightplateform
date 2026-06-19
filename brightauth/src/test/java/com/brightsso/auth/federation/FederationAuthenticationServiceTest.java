package com.brightsso.auth.federation;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FederationAuthenticationServiceTest {

    @Mock
    private CredentialService credentialService;

    @Mock
    private LdapAuthenticationService ldapAuthenticationService;

    @InjectMocks
    private FederationAuthenticationService federationAuthenticationService;

    @Test
    void authenticateUsesLocalCredentialsFirst() {
        User user = org.mockito.Mockito.mock(User.class);
        when(credentialService.authenticate(DefaultTenant.ID, "user@example.com", "secret"))
                .thenReturn(user);

        User result = federationAuthenticationService.authenticate("user@example.com", "secret");

        assertSame(user, result);
        verify(credentialService).authenticate(DefaultTenant.ID, "user@example.com", "secret");
    }

    @Test
    void authenticateFallsBackToLdapWhenLocalPasswordFails() {
        User user = org.mockito.Mockito.mock(User.class);
        when(credentialService.authenticate(DefaultTenant.ID, "user@example.com", "secret"))
                .thenThrow(new InvalidCredentialsException());
        when(ldapAuthenticationService.authenticate(DefaultTenant.ID, "user@example.com", "secret"))
                .thenReturn(user);

        User result = federationAuthenticationService.authenticate("user@example.com", "secret");

        assertSame(user, result);
        verify(ldapAuthenticationService).authenticate(DefaultTenant.ID, "user@example.com", "secret");
    }

    @Test
    void authenticateThrowsLocalFailureWhenLdapAlsoFails() {
        InvalidCredentialsException localFailure = new InvalidCredentialsException();
        when(credentialService.authenticate(DefaultTenant.ID, "user@example.com", "secret"))
                .thenThrow(localFailure);
        when(ldapAuthenticationService.authenticate(DefaultTenant.ID, "user@example.com", "secret"))
                .thenThrow(new InvalidCredentialsException());

        assertThrows(InvalidCredentialsException.class,
                () -> federationAuthenticationService.authenticate("user@example.com", "secret"));
    }
}
