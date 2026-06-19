package com.brightsso.gate.oauth.service;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.webauthn.WebAuthnCredentialRepository;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebAuthnServiceTest {

    @Mock
    private WebAuthnCredentialRepository credentialRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;

    private WebAuthnService webAuthnService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setIssuer(URI.create("http://localhost:8080"));
        webAuthnService = new WebAuthnService(
                credentialRepository,
                userRepository,
                properties,
                auditLogService
        );
    }

    @Test
    void listCredentialsReturnsStoredCredentials() {
        UUID userId = UUID.randomUUID();
        when(credentialRepository.findAllByUserId(userId)).thenReturn(List.of());

        assertEquals(0, webAuthnService.listCredentials(userId).size());
    }
}
