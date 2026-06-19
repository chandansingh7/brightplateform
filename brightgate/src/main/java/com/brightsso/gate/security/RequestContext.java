package com.brightsso.gate.security;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestContext {

    private RequestContext() {
    }

    public static String clientIp(HttpServletRequest request) {
        return RateLimitFilter.clientIp(request);
    }
}
