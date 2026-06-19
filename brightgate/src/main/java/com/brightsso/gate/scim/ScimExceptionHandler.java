package com.brightsso.gate.scim;

import com.brightsso.identity.exception.GroupNotFoundException;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.exception.UserNotFoundException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.UUID;

@RestControllerAdvice(basePackageClasses = ScimController.class)
public class ScimExceptionHandler {

    @ExceptionHandler(GroupNotFoundException.class)
    public ResponseEntity<Map<String, Object>> groupNotFound(GroupNotFoundException ex) {
        return ResponseEntity.status(404).body(error(404, "invalidValue", ex.getMessage()));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(UserNotFoundException ex) {
        return ResponseEntity.status(404).body(error(404, "invalidValue", ex.getMessage()));
    }

    @ExceptionHandler(ScimBadRequestException.class)
    public ResponseEntity<Map<String, Object>> badRequest(ScimBadRequestException ex) {
        return ResponseEntity.badRequest().body(error(400, "invalidValue", ex.getMessage()));
    }

    @ExceptionHandler(ScimConflictException.class)
    public ResponseEntity<Map<String, Object>> conflict(ScimConflictException ex) {
        return ResponseEntity.status(409).body(error(409, "uniqueness", ex.getMessage()));
    }

    @ExceptionHandler(IdentityException.class)
    public ResponseEntity<Map<String, Object>> identity(IdentityException ex) {
        return ResponseEntity.badRequest().body(error(400, "invalidValue", ex.getMessage()));
    }

    private static Map<String, Object> error(int status, String scimType, String detail) {
        return Map.of(
                "schemas", new String[]{"urn:ietf:params:scim:api:messages:2.0:Error"},
                "status", String.valueOf(status),
                "scimType", scimType,
                "detail", detail
        );
    }
}
