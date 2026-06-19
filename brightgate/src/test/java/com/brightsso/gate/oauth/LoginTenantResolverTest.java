package com.brightsso.gate.oauth;

import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.service.ClientApplicationService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginTenantResolverTest {

    @Mock
    private ClientApplicationService clientApplicationService;

    private LoginTenantResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new LoginTenantResolver(clientApplicationService);
    }

    @Test
    void bindsTenantFromAuthorizeQueryClientId() {
        UUID tenantId = UUID.randomUUID();
        Tenant tenant = new Tenant("Acme", "acme");
        org.springframework.test.util.ReflectionTestUtils.setField(tenant, "id", tenantId);
        ClientApplication client = mock(ClientApplication.class);
        when(client.getTenant()).thenReturn(tenant);
        when(clientApplicationService.requireEnabledClient("demo-app")).thenReturn(client);

        HttpSession session = mock(HttpSession.class);
        resolver.bindTenantFromAuthorizeQuery(
                session,
                "response_type=code&client_id=demo-app&redirect_uri=http%3A%2F%2Flocalhost&scope=openid"
        );

        verify(session).setAttribute(LoginSession.TENANT_ID, tenantId.toString());
    }

    @Test
    void defaultsToDefaultTenantWhenQueryMissingClientId() {
        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute(LoginSession.TENANT_ID)).thenReturn(null);

        assertEquals(DefaultTenant.ID, resolver.resolveLoginTenant(session));
    }
}
