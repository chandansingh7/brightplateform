package com.brightsso.lumenid;

public class OidcException extends LumenIdException {

    public OidcException(String message) {
        super(message);
    }

    public OidcException(String message, Throwable cause) {
        super(message, cause);
    }
}
