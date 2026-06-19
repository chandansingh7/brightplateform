package com.brightsso.identity.exception;

public class IdentityException extends RuntimeException {

    private final String errorCode;

    public IdentityException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
