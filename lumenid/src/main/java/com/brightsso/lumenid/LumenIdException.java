package com.brightsso.lumenid;

public class LumenIdException extends RuntimeException {

    public LumenIdException(String message) {
        super(message);
    }

    public LumenIdException(String message, Throwable cause) {
        super(message, cause);
    }
}
