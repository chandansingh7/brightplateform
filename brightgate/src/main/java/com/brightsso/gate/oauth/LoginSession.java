package com.brightsso.gate.oauth;

public final class LoginSession {

    public static final String USER_ID = "BRIGHTGATE_USER_ID";
    public static final String MFA_PENDING_USER_ID = "BRIGHTGATE_MFA_PENDING_USER_ID";
    public static final String MFA_TYPE = "BRIGHTGATE_MFA_TYPE";
    public static final String AUTHORIZE_QUERY = "BRIGHTGATE_OAUTH2_AUTHORIZE_QUERY";
    public static final String TENANT_ID = "BRIGHTGATE_LOGIN_TENANT_ID";

    private LoginSession() {
    }
}
