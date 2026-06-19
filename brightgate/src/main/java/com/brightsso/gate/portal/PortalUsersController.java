package com.brightsso.gate.portal;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.auth.mfa.MfaEnrollment;
import com.brightsso.auth.mfa.MfaService;
import com.brightsso.auth.password.PasswordResetService;
import com.brightsso.auth.token.RefreshTokenService;
import com.brightsso.gate.oauth.service.WebAuthnService;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.RoleService;
import com.brightsso.identity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Controller
@RequestMapping("/portal/users")
@Validated
public class PortalUsersController {

    private final UserService userService;
    private final CredentialService credentialService;
    private final MfaService mfaService;
    private final PasswordResetService passwordResetService;
    private final WebAuthnService webAuthnService;
    private final AuditLogService auditLogService;
    private final RoleService roleService;
    private final RefreshTokenService refreshTokenService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalUsersController(
            UserService userService,
            CredentialService credentialService,
            MfaService mfaService,
            PasswordResetService passwordResetService,
            WebAuthnService webAuthnService,
            AuditLogService auditLogService,
            RoleService roleService,
            RefreshTokenService refreshTokenService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.userService = userService;
        this.credentialService = credentialService;
        this.mfaService = mfaService;
        this.passwordResetService = passwordResetService;
        this.webAuthnService = webAuthnService;
        this.auditLogService = auditLogService;
        this.roleService = roleService;
        this.refreshTokenService = refreshTokenService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String users(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_READ);
        portalSupport.populateModel(model, session, "users");
        model.addAttribute("users", userService.listUsersByTenant(tenantId));
        return "portal/users";
    }

    @GetMapping("/new")
    public String newUserForm(HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        portalSupport.populateModel(model, session, "users");
        return "portal/user-form";
    }

    @PostMapping
    public String createUser(
            @RequestParam @NotBlank String email,
            @RequestParam @NotBlank String displayName,
            @RequestParam(required = false) String password,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        AuditContext auditContext = portalAuthorization.auditContext(request, session);
        try {
            User user = userService.createUser(new CreateUserCommand(tenantId, email, displayName, Set.of()));
            if (password != null && !password.isBlank()) {
                credentialService.setPassword(user.getId(), password);
            }
            passwordResetService.sendEmailVerification(user.getId(), auditContext);
            auditLogService.record(auditContext, AuditAction.USER_CREATED, "user", user.getId().toString(),
                    "User created via developer portal");
            redirectAttributes.addFlashAttribute("userCreated", true);
            return "redirect:/portal/users/" + user.getId() + "/password";
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/users/new";
        }
    }

    @GetMapping("/{id}/roles")
    public String userRolesForm(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.ROLES_WRITE);
        User user = userService.getUserByIdWithRoles(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.ROLES_WRITE);
        }
        portalSupport.populateModel(model, session, "users");
        model.addAttribute("user", user);
        model.addAttribute("roles", roleService.listRolesByTenant(tenantId));
        return "portal/user-roles";
    }

    @PostMapping("/{id}/roles")
    public String updateUserRoles(
            @PathVariable UUID id,
            @RequestParam(required = false) List<UUID> roleIds,
            HttpSession session,
            HttpServletRequest request
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.ROLES_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        User user = userService.getUserByIdWithRoles(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.ROLES_WRITE);
        }
        Set<UUID> selected = roleIds == null ? Set.of() : new LinkedHashSet<>(roleIds);
        userService.assignRoles(id, selected);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.USER_ROLES_UPDATED, "user", id.toString(), "Portal roles updated");
        return "redirect:/portal/users?rolesUpdated=true";
    }

    @GetMapping("/{id}/sessions")
    public String userSessions(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.SESSIONS_READ);
        User user = userService.getUserById(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.SESSIONS_READ);
        }
        portalSupport.populateModel(model, session, "users");
        model.addAttribute("user", user);
        model.addAttribute("sessions", refreshTokenService.listActiveSessions(id));
        return "portal/user-sessions";
    }

    @PostMapping("/{id}/sessions/{tokenId}/revoke")
    public String revokeSession(
            @PathVariable UUID id,
            @PathVariable UUID tokenId,
            HttpSession session,
            HttpServletRequest request
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.SESSIONS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        User user = userService.getUserById(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.SESSIONS_WRITE);
        }
        refreshTokenService.revokeSession(tokenId, id);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.OAUTH_SESSION_REVOKED, "user", id.toString(), "OAuth session revoked via portal");
        return "redirect:/portal/users/" + id + "/sessions";
    }

    @GetMapping("/{id}/password")
    public String passwordForm(@PathVariable UUID id, HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        User user = userService.getUserById(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.USERS_WRITE);
        }
        portalSupport.populateModel(model, session, "users");
        model.addAttribute("user", user);
        return "portal/user-password";
    }

    @PostMapping("/{id}/password")
    public String setPassword(
            @PathVariable UUID id,
            @RequestParam @NotBlank String password,
            HttpSession session,
            HttpServletRequest request
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        User user = userService.getUserById(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.USERS_WRITE);
        }
        credentialService.setPassword(id, password);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.USER_PASSWORD_SET, "user", id.toString(), "Password updated via developer portal");
        return "redirect:/portal/users?passwordUpdated=true";
    }

    @GetMapping("/{id}/mfa")
    public String mfaForm(@PathVariable UUID id, HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        User user = userService.getUserById(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.USERS_WRITE);
        }
        portalSupport.populateModel(model, session, "users");
        MfaEnrollment enrollment = mfaService.beginEnrollment(id);
        model.addAttribute("user", user);
        model.addAttribute("otpAuthUri", enrollment.otpAuthUri());
        model.addAttribute("secret", enrollment.secret());
        model.addAttribute("mfaEnabled", mfaService.isMfaEnabled(id));
        return "portal/user-mfa";
    }

    @PostMapping("/{id}/mfa/confirm")
    public String confirmMfa(
            @PathVariable UUID id,
            @RequestParam @NotBlank String code,
            HttpSession session,
            HttpServletRequest request
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        mfaService.confirmEnrollment(id, code);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.USER_MFA_ENROLLED, "user", id.toString(), "MFA enabled via developer portal");
        return "redirect:/portal/users?mfaEnabled=true";
    }

    @GetMapping("/{id}/passkeys")
    public String passkeysForm(@PathVariable UUID id, HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        User user = userService.getUserById(id);
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new PortalAccessDeniedException(PortalPermissions.USERS_WRITE);
        }
        portalSupport.populateModel(model, session, "users");
        model.addAttribute("user", user);
        model.addAttribute("credentials", webAuthnService.listCredentials(id));
        return "portal/user-passkeys";
    }

    @PostMapping("/{id}/mfa/email")
    public String enrollEmailMfa(@PathVariable UUID id, HttpSession session, HttpServletRequest request) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        mfaService.enrollEmailOtp(id);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.USER_MFA_ENROLLED, "user", id.toString(), "Email OTP MFA enabled via developer portal");
        return "redirect:/portal/users?mfaEnabled=true";
    }

    @PostMapping("/{id}/mfa/sms")
    public String enrollSmsMfa(
            @PathVariable UUID id,
            @RequestParam @NotBlank String phoneNumber,
            HttpSession session,
            HttpServletRequest request
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.USERS_WRITE);
        mfaService.enrollSmsOtp(id, phoneNumber);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.USER_MFA_ENROLLED, "user", id.toString(), "SMS OTP MFA enabled via developer portal");
        return "redirect:/portal/users?mfaEnabled=true";
    }
}
