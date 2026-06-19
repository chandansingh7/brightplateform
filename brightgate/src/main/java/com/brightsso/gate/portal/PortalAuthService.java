package com.brightsso.gate.portal;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.TenantService;
import com.brightsso.identity.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PortalAuthService {

    private final CredentialService credentialService;
    private final UserRepository userRepository;
    private final TenantService tenantService;

    public PortalAuthService(
            CredentialService credentialService,
            UserRepository userRepository,
            TenantService tenantService
    ) {
        this.credentialService = credentialService;
        this.userRepository = userRepository;
        this.tenantService = tenantService;
    }

    @Transactional
    public User authenticate(String tenantSlug, String email, String password) {
        UUID tenantId = resolveLoginTenantId(tenantSlug);
        User user = credentialService.authenticate(tenantId, email, password);
        assertPortalAccess(user);
        return user;
    }

    public void establishSession(HttpSession session, User user) {
        Set<String> permissions = resolvePermissions(user);
        session.setAttribute(PortalSession.USER_ID, user.getId().toString());
        session.setAttribute(PortalSession.TENANT_ID, user.getTenant().getId().toString());
        session.setAttribute(PortalSession.PERMISSIONS, permissions);
        session.removeAttribute(PortalSession.BOOTSTRAP_MODE);
        session.removeAttribute(PortalSession.LEGACY_ADMIN_FLAG);
    }

    public void establishBootstrapSession(HttpSession session) {
        session.setAttribute(PortalSession.BOOTSTRAP_MODE, Boolean.TRUE);
        session.setAttribute(PortalSession.TENANT_ID, DefaultTenant.ID.toString());
        session.removeAttribute(PortalSession.USER_ID);
        session.removeAttribute(PortalSession.PERMISSIONS);
        session.removeAttribute(PortalSession.LEGACY_ADMIN_FLAG);
    }

    public void logout(HttpSession session) {
        session.removeAttribute(PortalSession.USER_ID);
        session.removeAttribute(PortalSession.TENANT_ID);
        session.removeAttribute(PortalSession.PERMISSIONS);
        session.removeAttribute(PortalSession.BOOTSTRAP_MODE);
        session.removeAttribute(PortalSession.LEGACY_ADMIN_FLAG);
    }

    @Transactional(readOnly = true)
    public PortalContext currentContext(HttpSession session) {
        if (session != null && Boolean.TRUE.equals(session.getAttribute(PortalSession.BOOTSTRAP_MODE))) {
            return bootstrapContext(session);
        }

        if (session != null && Boolean.TRUE.equals(session.getAttribute(PortalSession.LEGACY_ADMIN_FLAG))) {
            return bootstrapContext(session);
        }

        UUID userId = readUuid(session, PortalSession.USER_ID);
        if (userId == null) {
            return null;
        }

        User user = userRepository.findByIdWithTenantAndRoles(userId)
                .orElse(null);
        if (user == null) {
            return null;
        }

        UUID selectedTenantId = readUuid(session, PortalSession.TENANT_ID);
        if (selectedTenantId == null) {
            selectedTenantId = user.getTenant().getId();
        }

        Set<String> permissions = readPermissions(session);
        if (permissions.isEmpty()) {
            permissions = resolvePermissions(user);
        }

        return new PortalContext(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getTenant().getId(),
                selectedTenantId,
                permissions,
                false
        );
    }

    @Transactional(readOnly = true)
    public void switchTenant(HttpSession session, UUID tenantId) {
        PortalContext context = currentContext(session);
        if (context == null) {
            throw new PortalAccessDeniedException(PortalPermissions.ACCESS);
        }
        if (context.bootstrapMode()) {
            session.setAttribute(PortalSession.TENANT_ID, tenantId.toString());
            return;
        }
        if (context.homeTenantId().equals(tenantId)) {
            session.setAttribute(PortalSession.TENANT_ID, tenantId.toString());
            return;
        }
        if (!context.hasPermission(PortalPermissions.TENANTS_WRITE)) {
            throw new PortalAccessDeniedException(PortalPermissions.TENANTS_WRITE);
        }
        tenantService.getById(tenantId);
        session.setAttribute(PortalSession.TENANT_ID, tenantId.toString());
    }

    public boolean isAuthenticated(HttpSession session) {
        return currentContext(session) != null;
    }

    private static PortalContext bootstrapContext(HttpSession session) {
        UUID tenantId = readUuid(session, PortalSession.TENANT_ID);
        if (tenantId == null) {
            tenantId = DefaultTenant.ID;
        }
        return new PortalContext(
                null,
                "bootstrap@local",
                "Bootstrap Admin",
                DefaultTenant.ID,
                tenantId,
                Set.of(),
                true
        );
    }

    private UUID resolveLoginTenantId(String tenantSlug) {
        if (tenantSlug == null || tenantSlug.isBlank()) {
            return DefaultTenant.ID;
        }
        try {
            Tenant tenant = tenantService.getBySlug(tenantSlug);
            return tenant.getId();
        } catch (TenantNotFoundException ex) {
            throw new InvalidCredentialsException();
        }
    }

    private static void assertPortalAccess(User user) {
        if (resolvePermissions(user).stream().noneMatch(PortalPermissions.ACCESS::equals)) {
            throw new AuthException("User is not permitted to access the developer portal");
        }
    }

    static Set<String> resolvePermissions(User user) {
        Set<String> permissions = new LinkedHashSet<>();
        for (Role role : user.getRoles()) {
            role.getPermissions().forEach(permission -> permissions.add(permission.getName()));
        }
        return permissions;
    }

    @SuppressWarnings("unchecked")
    private static Set<String> readPermissions(HttpSession session) {
        Object value = session.getAttribute(PortalSession.PERMISSIONS);
        if (value instanceof Set<?> set) {
            return set.stream().map(Object::toString).collect(Collectors.toCollection(LinkedHashSet::new));
        }
        return Set.of();
    }

    private static UUID readUuid(HttpSession session, String attribute) {
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(attribute);
        if (value instanceof String raw && !raw.isBlank()) {
            return UUID.fromString(raw);
        }
        return null;
    }
}
