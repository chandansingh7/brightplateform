package com.brightsso.identity.exception;

import java.util.UUID;

public class RoleNotFoundException extends IdentityException {

    public RoleNotFoundException(UUID roleId) {
        super("ROLE_NOT_FOUND", "Role not found: " + roleId);
    }
}
