package com.brightsso.identity.exception;

import java.util.UUID;

public class PermissionNotFoundException extends IdentityException {

    public PermissionNotFoundException(UUID permissionId) {
        super("PERMISSION_NOT_FOUND", "Permission not found: " + permissionId);
    }
}
