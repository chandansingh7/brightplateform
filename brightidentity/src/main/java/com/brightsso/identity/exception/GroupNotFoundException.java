package com.brightsso.identity.exception;

import java.util.UUID;

public class GroupNotFoundException extends IdentityException {

    public GroupNotFoundException(UUID groupId) {
        super("GROUP_NOT_FOUND", "Group not found: " + groupId);
    }

    public GroupNotFoundException(String name) {
        super("GROUP_NOT_FOUND", "Group not found: " + name);
    }
}
