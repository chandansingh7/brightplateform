package com.brightsso.identity.exception;

import java.util.UUID;

public class UserNotFoundException extends IdentityException {

    public UserNotFoundException(UUID userId) {
        super("USER_NOT_FOUND", "User not found: " + userId);
    }
}
