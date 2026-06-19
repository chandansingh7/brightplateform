package com.brightsso.gate.scim;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScimMetadataServiceTest {

    private final ScimMetadataService metadataService = new ScimMetadataService();

    @Test
    void schemasIncludesUserAndGroupDefinitions() {
        Map<String, Object> schemas = metadataService.schemas();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resources = (List<Map<String, Object>>) schemas.get("Resources");
        assertEquals(2, resources.size());
        assertTrue(resources.stream().anyMatch(resource -> "User".equals(resource.get("name"))));
        assertTrue(resources.stream().anyMatch(resource -> "Group".equals(resource.get("name"))));
    }

    @Test
    void resourceTypesIncludesUserAndGroupEndpoints() {
        Map<String, Object> resourceTypes = metadataService.resourceTypes();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resources = (List<Map<String, Object>>) resourceTypes.get("Resources");
        assertEquals(2, resources.size());
        assertTrue(resources.stream().anyMatch(resource -> "/Users".equals(resource.get("endpoint"))));
        assertTrue(resources.stream().anyMatch(resource -> "/Groups".equals(resource.get("endpoint"))));
    }
}
