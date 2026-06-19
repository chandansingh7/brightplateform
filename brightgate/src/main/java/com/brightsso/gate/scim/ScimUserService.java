package com.brightsso.gate.scim;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ScimUserService {

    private static final Pattern USERNAME_FILTER = Pattern.compile(
            "userName\\s+eq\\s+\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern EXTERNAL_ID_FILTER = Pattern.compile(
            "externalId\\s+eq\\s+\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern EMAIL_FILTER = Pattern.compile(
            "emails(?:\\[[^]]*])?\\.value\\s+eq\\s+\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE
    );

    private final ScimTenantResolver scimTenantResolver;
    private final UserService userService;
    private final AuditLogService auditLogService;
    private final ScimMapper scimMapper;

    public ScimUserService(
            ScimTenantResolver scimTenantResolver,
            UserService userService,
            AuditLogService auditLogService,
            ScimMapper scimMapper
    ) {
        this.scimTenantResolver = scimTenantResolver;
        this.userService = userService;
        this.auditLogService = auditLogService;
        this.scimMapper = scimMapper;
    }

    @Transactional(readOnly = true)
    public ScimListResponse<ScimUserResource> listUsers(String filter, int startIndex, int count) {
        UUID tenantId = scimTenantResolver.currentTenantId();
        List<User> users = userService.listUsersByTenant(tenantId);
        if (filter != null && !filter.isBlank()) {
            users = applyUserFilter(users, filter);
        }

        int fromIndex = Math.max(startIndex - 1, 0);
        int toIndex = Math.min(fromIndex + count, users.size());
        List<ScimUserResource> page = users.subList(Math.min(fromIndex, users.size()), toIndex).stream()
                .map(user -> scimMapper.toUserResource(user, baseUrl()))
                .toList();
        return ScimListResponse.of(page, users.size(), startIndex, count);
    }

    @Transactional(readOnly = true)
    public ScimUserResource getUser(UUID userId) {
        User user = userService.getUserById(userId);
        assertTenant(user);
        return scimMapper.toUserResource(user, baseUrl());
    }

    @Transactional
    public ScimUserResource createUser(ScimUserResource request) {
        UUID tenantId = scimTenantResolver.currentTenantId();
        String email = UserService.normalizeEmail(requireUserName(request));
        try {
            User user = userService.createUser(new CreateUserCommand(
                    tenantId,
                    email,
                    resolveDisplayName(request, email),
                    Set.of()
            ));
            user = userService.updateUserProfile(
                    user.getId(),
                    resolveDisplayName(request, email),
                    request.externalId(),
                    request.active() != null ? request.active() : true
            );
            auditLogService.record(
                    new AuditContext(tenantId, null, null, null),
                    AuditAction.SCIM_USER_CREATED,
                    "user",
                    user.getId().toString(),
                    "SCIM user created"
            );
            return scimMapper.toUserResource(user, baseUrl());
        } catch (DuplicateResourceException ex) {
            throw new ScimConflictException("User already exists: " + email);
        }
    }

    @Transactional
    public ScimUserResource replaceUser(UUID userId, ScimUserResource request) {
        User user = userService.getUserById(userId);
        assertTenant(user);
        user = userService.updateUserProfile(
                userId,
                resolveDisplayName(request, user.getEmail()),
                request.externalId(),
                request.active()
        );
        auditLogService.record(
                new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                AuditAction.SCIM_USER_UPDATED,
                "user",
                userId.toString(),
                "SCIM user replaced"
        );
        return scimMapper.toUserResource(user, baseUrl());
    }

    @Transactional
    public ScimUserResource patchUser(UUID userId, ScimPatchRequest request) {
        User user = userService.getUserById(userId);
        assertTenant(user);

        Boolean active = null;
        String displayName = null;
        String externalId = null;
        for (ScimPatchOperation operation : request.operations()) {
            if ("replace".equalsIgnoreCase(operation.op()) && operation.path() != null) {
                if ("active".equalsIgnoreCase(operation.path())) {
                    active = Boolean.parseBoolean(String.valueOf(operation.value()));
                }
            }
            if ("replace".equalsIgnoreCase(operation.op()) && operation.value() instanceof Map<?, ?> values) {
                if (values.containsKey("active")) {
                    active = Boolean.parseBoolean(String.valueOf(values.get("active")));
                }
                if (values.containsKey("displayName")) {
                    displayName = String.valueOf(values.get("displayName"));
                }
                if (values.containsKey("externalId")) {
                    externalId = String.valueOf(values.get("externalId"));
                }
            }
        }

        user = userService.updateUserProfile(userId, displayName, externalId, active);
        auditLogService.record(
                new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                AuditAction.SCIM_USER_UPDATED,
                "user",
                userId.toString(),
                "SCIM user patched"
        );
        return scimMapper.toUserResource(user, baseUrl());
    }

    @Transactional
    public void deactivateUser(UUID userId) {
        User user = userService.getUserById(userId);
        assertTenant(user);
        userService.disableUser(userId);
        auditLogService.record(
                new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                AuditAction.SCIM_USER_DELETED,
                "user",
                userId.toString(),
                "SCIM user deactivated"
        );
    }

    private void assertTenant(User user) {
        if (!user.getTenant().getId().equals(scimTenantResolver.currentTenantId())) {
            throw new UserNotFoundException(user.getId());
        }
    }

    private String baseUrl() {
        return "/scim/v2";
    }

    private static Optional<String> parseUserNameFilter(String filter) {
        Matcher matcher = USERNAME_FILTER.matcher(filter.trim());
        if (matcher.find()) {
            return Optional.of(matcher.group(1));
        }
        return Optional.empty();
    }

    private static List<User> applyUserFilter(List<User> users, String filter) {
        Optional<String> userName = parseUserNameFilter(filter);
        if (userName.isPresent()) {
            return users.stream()
                    .filter(user -> user.getEmail().equalsIgnoreCase(userName.get()))
                    .toList();
        }

        Matcher externalIdMatcher = EXTERNAL_ID_FILTER.matcher(filter.trim());
        if (externalIdMatcher.find()) {
            String externalId = externalIdMatcher.group(1);
            return users.stream()
                    .filter(user -> externalId.equals(user.getExternalId()))
                    .toList();
        }

        Matcher emailMatcher = EMAIL_FILTER.matcher(filter.trim());
        if (emailMatcher.find()) {
            String email = emailMatcher.group(1);
            return users.stream()
                    .filter(user -> user.getEmail().equalsIgnoreCase(email))
                    .toList();
        }

        return users;
    }

    private static String requireUserName(ScimUserResource request) {
        if (request.userName() == null || request.userName().isBlank()) {
            throw new ScimBadRequestException("userName is required");
        }
        return request.userName();
    }

    private static String resolveDisplayName(ScimUserResource request, String fallback) {
        if (request.displayName() != null && !request.displayName().isBlank()) {
            return request.displayName();
        }
        if (request.name() != null && request.name().formatted() != null && !request.name().formatted().isBlank()) {
            return request.name().formatted();
        }
        return fallback;
    }
}
