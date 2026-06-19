package com.brightsso.gate.scim;

import com.brightsso.identity.domain.Group;
import com.brightsso.identity.domain.User;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class ScimMapper {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;

    ScimUserResource toUserResource(User user, String baseUrl) {
        return new ScimUserResource(
                List.of("urn:ietf:params:scim:schemas:core:2.0:User"),
                user.getId().toString(),
                user.getExternalId(),
                user.getEmail(),
                user.getDisplayName(),
                new ScimName(user.getDisplayName()),
                List.of(new ScimEmail(user.getEmail(), true)),
                user.isEnabled(),
                new ScimMeta(
                        "User",
                        ISO.format(user.getCreatedAt()),
                        ISO.format(user.getUpdatedAt()),
                        baseUrl + "/Users/" + user.getId()
                )
        );
    }

    ScimGroupResource toGroupResource(Group group, String baseUrl) {
        List<Map<String, String>> members = group.getMembers().stream()
                .map(user -> Map.of(
                        "value", user.getId().toString(),
                        "$ref", baseUrl + "/Users/" + user.getId(),
                        "display", user.getEmail()
                ))
                .toList();
        return new ScimGroupResource(
                List.of("urn:ietf:params:scim:schemas:core:2.0:Group"),
                group.getId().toString(),
                group.getName(),
                members,
                new ScimMeta(
                        "Group",
                        ISO.format(group.getCreatedAt()),
                        ISO.format(group.getUpdatedAt()),
                        baseUrl + "/Groups/" + group.getId()
                )
        );
    }
}
