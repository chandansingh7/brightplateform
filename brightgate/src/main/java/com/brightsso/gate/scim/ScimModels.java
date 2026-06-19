package com.brightsso.gate.scim;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimListResponse<T>(
        @JsonProperty("schemas") List<String> schemas,
        @JsonProperty("totalResults") int totalResults,
        @JsonProperty("startIndex") int startIndex,
        @JsonProperty("itemsPerPage") int itemsPerPage,
        @JsonProperty("Resources") List<T> resources
) {
    public static <T> ScimListResponse<T> of(List<T> page, int totalResults, int startIndex, int count) {
        return new ScimListResponse<>(
                List.of("urn:ietf:params:scim:api:messages:2.0:ListResponse"),
                totalResults,
                startIndex,
                count,
                page
        );
    }
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimMeta(
        @JsonProperty("resourceType") String resourceType,
        @JsonProperty("created") String created,
        @JsonProperty("lastModified") String lastModified,
        @JsonProperty("location") String location
) {
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimName(
        @JsonProperty("formatted") String formatted
) {
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimEmail(
        @JsonProperty("value") String value,
        @JsonProperty("primary") boolean primary
) {
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimUserResource(
        @JsonProperty("schemas") List<String> schemas,
        @JsonProperty("id") String id,
        @JsonProperty("externalId") String externalId,
        @JsonProperty("userName") String userName,
        @JsonProperty("displayName") String displayName,
        @JsonProperty("name") ScimName name,
        @JsonProperty("emails") List<ScimEmail> emails,
        @JsonProperty("active") Boolean active,
        @JsonProperty("meta") ScimMeta meta
) {
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimGroupResource(
        @JsonProperty("schemas") List<String> schemas,
        @JsonProperty("id") String id,
        @JsonProperty("displayName") String displayName,
        @JsonProperty("members") List<Map<String, String>> members,
        @JsonProperty("meta") ScimMeta meta
) {
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimPatchRequest(
        @JsonProperty("schemas") List<String> schemas,
        @JsonProperty("Operations") List<ScimPatchOperation> operations
) {
}

@JsonInclude(JsonInclude.Include.NON_NULL)
record ScimPatchOperation(
        @JsonProperty("op") String op,
        @JsonProperty("path") String path,
        @JsonProperty("value") Object value
) {
}
