package com.brightsso.gate.scim;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component
public class ScimTenantResolver {

    public UUID currentTenantId() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            return ScimTenantContext.requireTenantId(servletAttributes.getRequest());
        }
        throw new IllegalStateException("SCIM tenant context is only available during HTTP requests");
    }
}
