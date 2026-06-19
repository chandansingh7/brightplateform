package com.brightsso.identity.exception;

public class DuplicateResourceException extends IdentityException {

    public DuplicateResourceException(String resource, String identifier) {
        super("DUPLICATE_" + resource.toUpperCase(), resource + " already exists: " + identifier);
    }
}
