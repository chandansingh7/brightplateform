package com.brightsso.gate.scim;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ScimMetadataService {

    public Map<String, Object> schemas() {
        return Map.of(
                "schemas", List.of("urn:ietf:params:scim:api:messages:2.0:ListResponse"),
                "totalResults", 2,
                "startIndex", 1,
                "itemsPerPage", 2,
                "Resources", List.of(userSchema(), groupSchema())
        );
    }

    public Map<String, Object> resourceTypes() {
        return Map.of(
                "schemas", List.of("urn:ietf:params:scim:api:messages:2.0:ListResponse"),
                "totalResults", 2,
                "startIndex", 1,
                "itemsPerPage", 2,
                "Resources", List.of(
                        Map.of(
                                "schemas", List.of("urn:ietf:params:scim:schemas:core:2.0:ResourceType"),
                                "id", "User",
                                "name", "User",
                                "endpoint", "/Users",
                                "schema", "urn:ietf:params:scim:schemas:core:2.0:User"
                        ),
                        Map.of(
                                "schemas", List.of("urn:ietf:params:scim:schemas:core:2.0:ResourceType"),
                                "id", "Group",
                                "name", "Group",
                                "endpoint", "/Groups",
                                "schema", "urn:ietf:params:scim:schemas:core:2.0:Group"
                        )
                )
        );
    }

    private static Map<String, Object> userSchema() {
        return Map.of(
                "schemas", List.of("urn:ietf:params:scim:schemas:core:2.0:Schema"),
                "id", "urn:ietf:params:scim:schemas:core:2.0:User",
                "name", "User",
                "attributes", List.of(
                        attribute("userName", "string", true),
                        attribute("displayName", "string", false),
                        attribute("externalId", "string", false),
                        attribute("active", "boolean", false)
                )
        );
    }

    private static Map<String, Object> groupSchema() {
        return Map.of(
                "schemas", List.of("urn:ietf:params:scim:schemas:core:2.0:Schema"),
                "id", "urn:ietf:params:scim:schemas:core:2.0:Group",
                "name", "Group",
                "attributes", List.of(
                        attribute("displayName", "string", true),
                        attribute("members", "complex", false)
                )
        );
    }

    private static Map<String, Object> attribute(String name, String type, boolean required) {
        return Map.of(
                "name", name,
                "type", type,
                "multiValued", false,
                "required", required,
                "mutability", "readWrite",
                "returned", "default",
                "uniqueness", "none"
        );
    }
}
