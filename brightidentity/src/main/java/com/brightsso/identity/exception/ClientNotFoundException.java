package com.brightsso.identity.exception;

public class ClientNotFoundException extends IdentityException {

    public ClientNotFoundException(String clientId) {
        super("CLIENT_NOT_FOUND", "OIDC client not found: " + clientId);
    }

    public static ClientNotFoundException byId(java.util.UUID id) {
        return new ClientNotFoundException(id.toString());
    }
}
