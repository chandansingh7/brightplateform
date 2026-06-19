package com.brightsso.identity.service;

import com.brightsso.identity.domain.Group;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.exception.GroupNotFoundException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.GroupRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;

    public GroupService(
            GroupRepository groupRepository,
            TenantRepository tenantRepository,
            UserRepository userRepository
    ) {
        this.groupRepository = groupRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Group> listByTenant(UUID tenantId) {
        return groupRepository.findAllByTenantIdWithTenant(tenantId);
    }

    @Transactional(readOnly = true)
    public Group getByIdAndTenant(UUID groupId, UUID tenantId) {
        return groupRepository.findByIdAndTenantIdWithMembers(groupId, tenantId)
                .orElseThrow(() -> new GroupNotFoundException(groupId));
    }

    @Transactional(readOnly = true)
    public Group getByName(UUID tenantId, String name) {
        return groupRepository.findByTenantIdAndName(tenantId, name.trim())
                .orElseThrow(() -> new GroupNotFoundException(name));
    }

    @Transactional
    public Group createGroup(CreateGroupCommand command) {
        Tenant tenant = tenantRepository.findById(command.tenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.tenantId()));
        String normalizedName = normalizeName(command.name());
        if (groupRepository.existsByTenantIdAndName(tenant.getId(), normalizedName)) {
            throw new DuplicateResourceException("Group", normalizedName);
        }
        Group group = new Group(tenant, normalizedName, command.description());
        return groupRepository.save(group);
    }

    @Transactional
    public Group updateGroup(UUID groupId, UUID tenantId, UpdateGroupCommand command) {
        Group group = getByIdAndTenant(groupId, tenantId);
        String normalizedName = normalizeName(command.name());
        if (!group.getName().equals(normalizedName)
                && groupRepository.existsByTenantIdAndName(tenantId, normalizedName)) {
            throw new DuplicateResourceException("Group", normalizedName);
        }
        group.setName(normalizedName);
        group.setDescription(command.description());
        return groupRepository.save(group);
    }

    @Transactional
    public void deleteGroup(UUID groupId, UUID tenantId) {
        Group group = getByIdAndTenant(groupId, tenantId);
        groupRepository.delete(group);
    }

    @Transactional
    public Group replaceMembers(UUID groupId, UUID tenantId, Set<UUID> userIds) {
        Group group = getByIdAndTenant(groupId, tenantId);
        group.getMembers().clear();
        for (UUID userId : userIds) {
            User user = requireTenantUser(userId, tenantId);
            user.joinGroup(group);
        }
        return groupRepository.save(group);
    }

    @Transactional
    public Group addMember(UUID groupId, UUID tenantId, UUID userId) {
        Group group = getByIdAndTenant(groupId, tenantId);
        User user = requireTenantUser(userId, tenantId);
        user.joinGroup(group);
        return groupRepository.save(group);
    }

    @Transactional
    public Group removeMember(UUID groupId, UUID tenantId, UUID userId) {
        Group group = getByIdAndTenant(groupId, tenantId);
        User user = requireTenantUser(userId, tenantId);
        user.leaveGroup(group);
        return groupRepository.save(group);
    }

    private User requireTenantUser(UUID userId, UUID tenantId) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        if (!user.getTenant().getId().equals(tenantId)) {
            throw new UserNotFoundException(userId);
        }
        return user;
    }

    public static String normalizeName(String name) {
        return name.trim();
    }
}
