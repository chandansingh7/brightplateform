package com.brightsso.gate.portal;

import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.Group;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.CreateGroupCommand;
import com.brightsso.identity.service.GroupService;
import com.brightsso.identity.service.UpdateGroupCommand;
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
@RequestMapping("/portal/groups")
@Validated
public class PortalGroupsController {

    private final GroupService groupService;
    private final UserService userService;
    private final AuditLogService auditLogService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalGroupsController(
            GroupService groupService,
            UserService userService,
            AuditLogService auditLogService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.groupService = groupService;
        this.userService = userService;
        this.auditLogService = auditLogService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String groups(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_READ);
        portalSupport.populateModel(model, session, "groups");
        model.addAttribute("groups", groupService.listByTenant(tenantId));
        return "portal/groups";
    }

    @GetMapping("/new")
    public String newGroupForm(HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        portalSupport.populateModel(model, session, "groups");
        return "portal/group-form";
    }

    @PostMapping
    public String createGroup(
            @RequestParam @NotBlank String name,
            @RequestParam(required = false) String description,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        try {
            Group group = groupService.createGroup(new CreateGroupCommand(tenantId, name, PortalSupport.blankToNull(description)));
            auditLogService.record(portalAuthorization.auditContext(request, session),
                    AuditAction.GROUP_CREATED, "group", group.getId().toString(), "Group created via portal");
            redirectAttributes.addFlashAttribute("groupCreated", true);
            return "redirect:/portal/groups";
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/groups/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editGroupForm(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        Group group = groupService.getByIdAndTenant(id, tenantId);
        portalSupport.populateModel(model, session, "groups");
        model.addAttribute("group", group);
        return "portal/group-form";
    }

    @PostMapping("/{id}")
    public String updateGroup(
            @PathVariable UUID id,
            @RequestParam @NotBlank String name,
            @RequestParam(required = false) String description,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        try {
            groupService.updateGroup(id, tenantId, new UpdateGroupCommand(name, PortalSupport.blankToNull(description)));
            auditLogService.record(portalAuthorization.auditContext(request, session),
                    AuditAction.GROUP_UPDATED, "group", id.toString(), "Group updated via portal");
            redirectAttributes.addFlashAttribute("groupUpdated", true);
            return "redirect:/portal/groups";
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/groups/" + id + "/edit";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteGroup(
            @PathVariable UUID id,
            HttpSession session,
            HttpServletRequest request
    ) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        groupService.deleteGroup(id, tenantId);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.GROUP_DELETED, "group", id.toString(), "Group deleted via portal");
        return "redirect:/portal/groups?groupDeleted=true";
    }

    @GetMapping("/{id}/members")
    public String groupMembers(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        Group group = groupService.getByIdAndTenant(id, tenantId);
        portalSupport.populateModel(model, session, "groups");
        model.addAttribute("group", group);
        model.addAttribute("users", userService.listUsersByTenant(tenantId));
        return "portal/group-members";
    }

    @PostMapping("/{id}/members")
    public String updateGroupMembers(
            @PathVariable UUID id,
            @RequestParam(required = false) List<UUID> userIds,
            HttpSession session,
            HttpServletRequest request
    ) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.GROUPS_WRITE);
        Set<UUID> members = userIds == null ? Set.of() : new LinkedHashSet<>(userIds);
        groupService.replaceMembers(id, tenantId, members);
        auditLogService.record(portalAuthorization.auditContext(request, session),
                AuditAction.GROUP_MEMBERS_UPDATED, "group", id.toString(), "Group members updated via portal");
        return "redirect:/portal/groups?membersUpdated=true";
    }
}
