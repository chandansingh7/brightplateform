package com.brightsso.auth.exception;

import java.util.UUID;

public class AccountDisabledException extends AuthException {

    public AccountDisabledException(UUID userId) {
        super("Account is disabled: " + userId);
    }
}
