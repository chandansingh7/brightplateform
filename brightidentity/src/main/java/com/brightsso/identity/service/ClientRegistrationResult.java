package com.brightsso.identity.service;

import com.brightsso.identity.domain.ClientApplication;

public record ClientRegistrationResult(
        ClientApplication client,
        String plainTextSecret
) {
}
