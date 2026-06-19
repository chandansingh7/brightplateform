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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GROUP_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID USER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private GroupService groupService;

    @Test
    void createGroupPersistsNewGroup() {
        Tenant tenant = tenantWithId(TENANT_ID);
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(groupRepository.existsByTenantIdAndName(TENANT_ID, "developers")).thenReturn(false);
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Group group = groupService.createGroup(new CreateGroupCommand(TENANT_ID, "developers", "Engineering"));

        assertEquals("developers", group.getName());
        assertEquals("Engineering", group.getDescription());
        verify(groupRepository).save(any(Group.class));
    }

    @Test
    void createGroupRejectsDuplicateName() {
        Tenant tenant = tenantWithId(TENANT_ID);
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(groupRepository.existsByTenantIdAndName(TENANT_ID, "developers")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> groupService.createGroup(new CreateGroupCommand(TENANT_ID, "developers", null)));
    }

    @Test
    void replaceMembersAssignsTenantUsers() {
        Tenant tenant = tenantWithId(TENANT_ID);
        Group group = new Group(tenant, "developers", null);
        User user = new User(tenant, "dev@example.com", "Developer");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(groupRepository.findByIdAndTenantIdWithMembers(GROUP_ID, TENANT_ID)).thenReturn(Optional.of(group));
        when(userRepository.findByIdWithTenant(USER_ID)).thenReturn(Optional.of(user));
        when(groupRepository.save(group)).thenReturn(group);

        Group updated = groupService.replaceMembers(GROUP_ID, TENANT_ID, Set.of(USER_ID));

        assertEquals(1, updated.getMembers().size());
        verify(groupRepository).save(group);
    }

    @Test
    void replaceMembersRejectsUserFromAnotherTenant() {
        Tenant tenant = tenantWithId(TENANT_ID);
        Tenant otherTenant = tenantWithId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
        Group group = new Group(tenant, "developers", null);
        User user = new User(otherTenant, "dev@example.com", "Developer");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(groupRepository.findByIdAndTenantIdWithMembers(GROUP_ID, TENANT_ID)).thenReturn(Optional.of(group));
        when(userRepository.findByIdWithTenant(USER_ID)).thenReturn(Optional.of(user));

        assertThrows(UserNotFoundException.class,
                () -> groupService.replaceMembers(GROUP_ID, TENANT_ID, new LinkedHashSet<>(Set.of(USER_ID))));
    }

    private static Tenant tenantWithId(UUID tenantId) {
        Tenant tenant = new Tenant("Default", "default");
        ReflectionTestUtils.setField(tenant, "id", tenantId);
        return tenant;
    }

    @Test
    void getByIdAndTenantThrowsWhenMissing() {
        when(groupRepository.findByIdAndTenantIdWithMembers(GROUP_ID, TENANT_ID)).thenReturn(Optional.empty());

        assertThrows(GroupNotFoundException.class, () -> groupService.getByIdAndTenant(GROUP_ID, TENANT_ID));
    }
}
