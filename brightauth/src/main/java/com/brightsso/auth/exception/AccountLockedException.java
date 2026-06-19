package com.brightsso.auth.exception;

import java.util.UUID;

public class AccountLockedException extends AuthException {

    public AccountLockedException(UUID userId) {
        super("Account is locked: " + userId);
    }
}
