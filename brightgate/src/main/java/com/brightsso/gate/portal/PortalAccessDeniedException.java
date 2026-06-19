package com.brightsso.gate.portal;

public class PortalAccessDeniedException extends RuntimeException {

    public PortalAccessDeniedException(String permission) {
        super("Missing portal permission: " + permission);
    }
}
