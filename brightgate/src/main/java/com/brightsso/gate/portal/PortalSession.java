package com.brightsso.gate.portal;

public final class PortalSession {

    public static final String USER_ID = "BRIGHTGATE_PORTAL_USER_ID";
    public static final String TENANT_ID = "BRIGHTGATE_PORTAL_TENANT_ID";
    public static final String PERMISSIONS = "BRIGHTGATE_PORTAL_PERMISSIONS";
    public static final String BOOTSTRAP_MODE = "BRIGHTGATE_PORTAL_BOOTSTRAP_MODE";

    /** @deprecated use {@link #USER_ID} portal account session */
    @Deprecated
    public static final String LEGACY_ADMIN_FLAG = "BRIGHTGATE_ADMIN_AUTHENTICATED";

    private PortalSession() {
    }
}
