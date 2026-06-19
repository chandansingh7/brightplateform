package com.brightsso.gate.scim;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.Group;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.GroupNotFoundException;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.service.CreateGroupCommand;
import com.brightsso.identity.service.GroupService;
import com.brightsso.identity.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ScimGroupService {

    private static final Pattern DISPLAY_NAME_FILTER = Pattern.compile(
            "displayName\\s+eq\\s+\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE
    );

    private final ScimTenantResolver scimTenantResolver;
    private final GroupService groupService;
    private final UserService userService;
    private final AuditLogService auditLogService;
    private final ScimMapper scimMapper;

    public ScimGroupService(
            ScimTenantResolver scimTenantResolver,
            GroupService groupService,
            UserService userService,
            AuditLogService auditLogService,
            ScimMapper scimMapper
    ) {
        this.scimTenantResolver = scimTenantResolver;
        this.groupService = groupService;
        this.userService = userService;
        this.auditLogService = auditLogService;
        this.scimMapper = scimMapper;
    }

    @Transactional(readOnly = true)
    public ScimListResponse<ScimGroupResource> listGroups(String filter, int startIndex, int count) {
        UUID tenantId = scimTenantResolver.currentTenantId();
        List<Group> groups = groupService.listByTenant(tenantId);
        if (filter != null && !filter.isBlank()) {
            Matcher matcher = DISPLAY_NAME_FILTER.matcher(filter.trim());
            if (matcher.find()) {
                String displayName = matcher.group(1);
                groups = groups.stream()
                        .filter(group -> group.getName().equalsIgnoreCase(displayName))
                        .toList();
            }
        }
        int fromIndex = Math.max(startIndex - 1, 0);
        int toIndex = Math.min(fromIndex + count, groups.size());
        List<ScimGroupResource> page = groups.subList(Math.min(fromIndex, groups.size()), toIndex).stream()
                .map(group -> scimMapper.toGroupResource(group, baseUrl()))
                .toList();
        return new ScimListResponse<>(
                List.of("urn:ietf:params:scim:api:messages:2.0:ListResponse"),
                groups.size(),
                startIndex,
                count,
                page
        );
    }

    @Transactional(readOnly = true)
    public ScimGroupResource getGroup(UUID groupId) {
        Group group = groupService.getByIdAndTenant(groupId, scimTenantResolver.currentTenantId());
        return scimMapper.toGroupResource(group, baseUrl());
    }

    @Transactional
    public ScimGroupResource createGroup(ScimGroupResource request) {
        if (request.displayName() == null || request.displayName().isBlank()) {
            throw new ScimBadRequestException("displayName is required");
        }
        try {
            Group group = groupService.createGroup(new CreateGroupCommand(
                    scimTenantResolver.currentTenantId(),
                    request.displayName(),
                    null
            ));
            if (request.members() != null && !request.members().isEmpty()) {
                group = groupService.replaceMembers(group.getId(), scimTenantResolver.currentTenantId(), memberIds(request));
            }
            auditLogService.record(
                    new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                    AuditAction.SCIM_GROUP_CREATED,
                    "group",
                    group.getId().toString(),
                    "SCIM group created"
            );
            return scimMapper.toGroupResource(group, baseUrl());
        } catch (DuplicateResourceException ex) {
            throw new ScimConflictException("Group already exists: " + request.displayName());
        }
    }

    @Transactional
    public ScimGroupResource replaceGroup(UUID groupId, ScimGroupResource request) {
        Group group = groupService.updateGroup(
                groupId,
                scimTenantResolver.currentTenantId(),
                new com.brightsso.identity.service.UpdateGroupCommand(request.displayName(), null)
        );
        group = groupService.replaceMembers(groupId, scimTenantResolver.currentTenantId(), memberIds(request));
        auditLogService.record(
                new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                AuditAction.SCIM_GROUP_UPDATED,
                "group",
                groupId.toString(),
                "SCIM group replaced"
        );
        return scimMapper.toGroupResource(group, baseUrl());
    }

    @Transactional
    public ScimGroupResource patchGroup(UUID groupId, ScimPatchRequest request) {
        Group group = groupService.getByIdAndTenant(groupId, scimTenantResolver.currentTenantId());
        for (ScimPatchOperation operation : request.operations()) {
            if (!"add".equalsIgnoreCase(operation.op()) && !"remove".equalsIgnoreCase(operation.op())) {
                continue;
            }
            if ("members".equalsIgnoreCase(operation.path()) && operation.value() instanceof List<?> values) {
                for (Object value : values) {
                    if (!(value instanceof Map<?, ?> member)) {
                        continue;
                    }
                    UUID userId = UUID.fromString(String.valueOf(member.get("value")));
                    if ("add".equalsIgnoreCase(operation.op())) {
                        group = groupService.addMember(groupId, scimTenantResolver.currentTenantId(), userId);
                    } else {
                        group = groupService.removeMember(groupId, scimTenantResolver.currentTenantId(), userId);
                    }
                }
            }
        }
        auditLogService.record(
                new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                AuditAction.SCIM_GROUP_UPDATED,
                "group",
                groupId.toString(),
                "SCIM group patched"
        );
        return scimMapper.toGroupResource(group, baseUrl());
    }

    @Transactional
    public void deleteGroup(UUID groupId) {
        groupService.deleteGroup(groupId, scimTenantResolver.currentTenantId());
        auditLogService.record(
                new AuditContext(scimTenantResolver.currentTenantId(), null, null, null),
                AuditAction.SCIM_GROUP_DELETED,
                "group",
                groupId.toString(),
                "SCIM group deleted"
        );
    }

    private Set<UUID> memberIds(ScimGroupResource request) {
        if (request.members() == null) {
            return Set.of();
        }
        return request.members().stream()
                .map(member -> UUID.fromString(member.get("value")))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String baseUrl() {
        return "/scim/v2";
    }
}
