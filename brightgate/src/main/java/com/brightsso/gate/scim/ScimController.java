package com.brightsso.gate.scim;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/scim/v2")
@Tag(name = "SCIM 2.0", description = "User and group provisioning (RFC 7644)")
@SecurityRequirement(name = "scimBearer")
public class ScimController {

    private final ScimUserService scimUserService;
    private final ScimGroupService scimGroupService;
    private final ScimMetadataService scimMetadataService;

    public ScimController(
            ScimUserService scimUserService,
            ScimGroupService scimGroupService,
            ScimMetadataService scimMetadataService
    ) {
        this.scimUserService = scimUserService;
        this.scimGroupService = scimGroupService;
        this.scimMetadataService = scimMetadataService;
    }

    @GetMapping(value = "/Schemas", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "SCIM schema definitions")
    public Map<String, Object> schemas() {
        return scimMetadataService.schemas();
    }

    @GetMapping(value = "/ResourceTypes", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "SCIM resource types")
    public Map<String, Object> resourceTypes() {
        return scimMetadataService.resourceTypes();
    }

    @GetMapping(value = "/ServiceProviderConfig", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "SCIM service provider configuration")
    public Map<String, Object> serviceProviderConfig() {
        return Map.of(
                "schemas", new String[]{"urn:ietf:params:scim:schemas:core:2.0:ServiceProviderConfig"},
                "patch", Map.of("supported", true),
                "filter", Map.of("supported", true, "maxResults", 200),
                "authenticationSchemes", new Object[]{
                        Map.of(
                                "type", "oauthbearertoken",
                                "name", "OAuth Bearer Token",
                                "description", "SCIM bearer token configured via BRIGHTPLATEFORM_SCIM_BEARER_TOKEN"
                        )
                }
        );
    }

    @GetMapping(value = "/Users", produces = "application/scim+json")
    @Operation(summary = "List SCIM users")
    public ScimListResponse<ScimUserResource> listUsers(
            @RequestParam(required = false) String filter,
            @RequestParam(defaultValue = "1") int startIndex,
            @RequestParam(defaultValue = "100") int count
    ) {
        return scimUserService.listUsers(filter, startIndex, count);
    }

    @GetMapping(value = "/Users/{id}", produces = "application/scim+json")
    public ScimUserResource getUser(@PathVariable UUID id) {
        return scimUserService.getUser(id);
    }

    @PostMapping(value = "/Users", produces = "application/scim+json", consumes = "application/scim+json")
    public ScimUserResource createUser(@RequestBody ScimUserResource request) {
        return scimUserService.createUser(request);
    }

    @PutMapping(value = "/Users/{id}", produces = "application/scim+json", consumes = "application/scim+json")
    public ScimUserResource replaceUser(@PathVariable UUID id, @RequestBody ScimUserResource request) {
        return scimUserService.replaceUser(id, request);
    }

    @PatchMapping(value = "/Users/{id}", produces = "application/scim+json", consumes = "application/scim+json")
    public ScimUserResource patchUser(@PathVariable UUID id, @RequestBody ScimPatchRequest request) {
        return scimUserService.patchUser(id, request);
    }

    @DeleteMapping("/Users/{id}")
    public void deleteUser(@PathVariable UUID id) {
        scimUserService.deactivateUser(id);
    }

    @GetMapping(value = "/Groups", produces = "application/scim+json")
    public ScimListResponse<ScimGroupResource> listGroups(
            @RequestParam(required = false) String filter,
            @RequestParam(defaultValue = "1") int startIndex,
            @RequestParam(defaultValue = "100") int count
    ) {
        return scimGroupService.listGroups(filter, startIndex, count);
    }

    @GetMapping(value = "/Groups/{id}", produces = "application/scim+json")
    public ScimGroupResource getGroup(@PathVariable UUID id) {
        return scimGroupService.getGroup(id);
    }

    @PostMapping(value = "/Groups", produces = "application/scim+json", consumes = "application/scim+json")
    public ScimGroupResource createGroup(@RequestBody ScimGroupResource request) {
        return scimGroupService.createGroup(request);
    }

    @PutMapping(value = "/Groups/{id}", produces = "application/scim+json", consumes = "application/scim+json")
    public ScimGroupResource replaceGroup(@PathVariable UUID id, @RequestBody ScimGroupResource request) {
        return scimGroupService.replaceGroup(id, request);
    }

    @PatchMapping(value = "/Groups/{id}", produces = "application/scim+json", consumes = "application/scim+json")
    public ScimGroupResource patchGroup(@PathVariable UUID id, @RequestBody ScimPatchRequest request) {
        return scimGroupService.patchGroup(id, request);
    }

    @DeleteMapping("/Groups/{id}")
    public void deleteGroup(@PathVariable UUID id) {
        scimGroupService.deleteGroup(id);
    }
}
