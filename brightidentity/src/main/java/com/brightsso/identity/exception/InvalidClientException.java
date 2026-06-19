package com.brightsso.identity.exception;

public class InvalidClientException extends IdentityException {

    public InvalidClientException(String message) {
        super("INVALID_CLIENT", message);
    }
}
