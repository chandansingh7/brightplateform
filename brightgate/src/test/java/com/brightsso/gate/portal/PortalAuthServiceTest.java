package com.brightsso.gate.portal;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.Permission;
import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.TenantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortalAuthServiceTest {

    @Mock
    private CredentialService credentialService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantService tenantService;

    private PortalAuthService portalAuthService;

    @BeforeEach
    void setUp() {
        portalAuthService = new PortalAuthService(credentialService, userRepository, tenantService);
    }

    @Test
    void establishSessionStoresPermissions() {
        User user = portalUserWithTenantId();
        MockHttpSession session = new MockHttpSession();

        portalAuthService.establishSession(session, user);

        assertEquals(user.getId().toString(), session.getAttribute(PortalSession.USER_ID));
        assertTrue(((Set<?>) session.getAttribute(PortalSession.PERMISSIONS)).contains(PortalPermissions.ACCESS));
    }

    @Test
    void bootstrapModeGrantsAllPermissions() {
        MockHttpSession session = new MockHttpSession();
        portalAuthService.establishBootstrapSession(session);

        PortalContext context = portalAuthService.currentContext(session);

        assertTrue(context.bootstrapMode());
        assertTrue(context.hasPermission(PortalPermissions.AUDIT_READ));
    }

    @Test
    void resolvePermissionsRequiresPortalAccessRole() {
        User user = portalUser();
        assertTrue(PortalAuthService.resolvePermissions(user).contains(PortalPermissions.APPLICATIONS_READ));
    }

    @Test
    void userWithoutPortalRoleHasNoAccessPermission() {
        User user = new User(org.mockito.Mockito.mock(Tenant.class), "user@example.com", "User");
        assertFalse(PortalAuthService.resolvePermissions(user).contains(PortalPermissions.ACCESS));
    }

    private static User portalUser() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        User user = new User(tenant, "admin@localhost", "Admin");

        Role role = new Role(tenant, "developer", "Developer");
        role.grantPermission(new Permission("portal", "access", "Portal access"));
        role.grantPermission(new Permission("applications", "read", "Read apps"));
        user.assignRole(role);
        return user;
    }

    private static User portalUserWithTenantId() {
        Tenant tenant = org.mockito.Mockito.mock(Tenant.class);
        org.mockito.Mockito.when(tenant.getId()).thenReturn(DefaultTenant.ID);
        User user = new User(tenant, "admin@localhost", "Admin");
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", UUID.randomUUID());

        Role role = new Role(tenant, "developer", "Developer");
        role.grantPermission(new Permission("portal", "access", "Portal access"));
        role.grantPermission(new Permission("applications", "read", "Read apps"));
        user.assignRole(role);
        return user;
    }
}
