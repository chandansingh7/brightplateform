package com.brightsso.identity.audit;

public final class AuditAction {

    public static final String USER_LOGIN_SUCCESS = "USER_LOGIN_SUCCESS";
    public static final String USER_LOGIN_FAILED = "USER_LOGIN_FAILED";
    public static final String USER_MFA_VERIFIED = "USER_MFA_VERIFIED";
    public static final String USER_MFA_FAILED = "USER_MFA_FAILED";
    public static final String USER_PASSWORD_SET = "USER_PASSWORD_SET";
    public static final String USER_PASSWORD_RESET_REQUESTED = "USER_PASSWORD_RESET_REQUESTED";
    public static final String USER_PASSWORD_RESET_COMPLETED = "USER_PASSWORD_RESET_COMPLETED";
    public static final String USER_EMAIL_VERIFICATION_SENT = "USER_EMAIL_VERIFICATION_SENT";
    public static final String USER_EMAIL_VERIFIED = "USER_EMAIL_VERIFIED";
    public static final String USER_WEBAUTHN_REGISTERED = "USER_WEBAUTHN_REGISTERED";
    public static final String USER_WEBAUTHN_AUTHENTICATED = "USER_WEBAUTHN_AUTHENTICATED";
    public static final String USER_CREATED = "USER_CREATED";
    public static final String USER_MFA_ENROLLED = "USER_MFA_ENROLLED";
    public static final String OAUTH_TOKEN_ISSUED = "OAUTH_TOKEN_ISSUED";
    public static final String OAUTH_TOKEN_REFRESHED = "OAUTH_TOKEN_REFRESHED";
    public static final String OAUTH_TOKEN_REVOKED = "OAUTH_TOKEN_REVOKED";
    public static final String OAUTH_CLIENT_CREDENTIALS_ISSUED = "OAUTH_CLIENT_CREDENTIALS_ISSUED";
    public static final String OAUTH_TOKEN_INTROSPECTED = "OAUTH_TOKEN_INTROSPECTED";
    public static final String RATE_LIMIT_EXCEEDED = "RATE_LIMIT_EXCEEDED";
    public static final String CLIENT_REGISTERED = "CLIENT_REGISTERED";
    public static final String CLIENT_UPDATED = "CLIENT_UPDATED";
    public static final String CLIENT_DISABLED = "CLIENT_DISABLED";
    public static final String CLIENT_SECRET_REGENERATED = "CLIENT_SECRET_REGENERATED";
    public static final String PORTAL_LOGIN_SUCCESS = "PORTAL_LOGIN_SUCCESS";
    public static final String PORTAL_LOGIN_FAILED = "PORTAL_LOGIN_FAILED";
    public static final String PORTAL_LOGOUT = "PORTAL_LOGOUT";
    public static final String PORTAL_TENANT_SWITCHED = "PORTAL_TENANT_SWITCHED";
    public static final String TENANT_CREATED = "TENANT_CREATED";
    public static final String USER_ROLES_UPDATED = "USER_ROLES_UPDATED";
    public static final String OAUTH_SESSION_REVOKED = "OAUTH_SESSION_REVOKED";
    public static final String SCIM_USER_CREATED = "SCIM_USER_CREATED";
    public static final String SCIM_USER_UPDATED = "SCIM_USER_UPDATED";
    public static final String SCIM_USER_DELETED = "SCIM_USER_DELETED";
    public static final String SCIM_GROUP_CREATED = "SCIM_GROUP_CREATED";
    public static final String SCIM_GROUP_UPDATED = "SCIM_GROUP_UPDATED";
    public static final String SCIM_GROUP_DELETED = "SCIM_GROUP_DELETED";
    public static final String GROUP_CREATED = "GROUP_CREATED";
    public static final String GROUP_UPDATED = "GROUP_UPDATED";
    public static final String GROUP_DELETED = "GROUP_DELETED";
    public static final String GROUP_MEMBERS_UPDATED = "GROUP_MEMBERS_UPDATED";
    public static final String API_SCOPE_CREATED = "API_SCOPE_CREATED";
    public static final String API_SCOPE_DELETED = "API_SCOPE_DELETED";
    public static final String SCIM_TOKEN_ISSUED = "SCIM_TOKEN_ISSUED";
    public static final String SCIM_TOKEN_REVOKED = "SCIM_TOKEN_REVOKED";
    public static final String TENANT_BRANDING_UPDATED = "TENANT_BRANDING_UPDATED";

    private AuditAction() {
    }
}
