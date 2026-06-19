package com.brightsso.identity.service;

import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.ClientNotFoundException;
import com.brightsso.identity.exception.InvalidClientException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.ClientApplicationRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.security.ClientSecretService;
import org.junit.jupiter.api.BeforeEach;
import com.brightsso.identity.security.ClientPublicKeyValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientApplicationServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private ClientApplicationRepository clientApplicationRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private ClientSecretService clientSecretService;

    @Mock
    private ApiScopeService apiScopeService;

    @InjectMocks
    private ClientApplicationService clientApplicationService;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = new Tenant("Default", "default");
        org.springframework.test.util.ReflectionTestUtils.setField(tenant, "id", TENANT_ID);
        lenient().when(apiScopeService.isScopeAllowedForTenant(eq(TENANT_ID), anyString()))
                .thenAnswer(invocation -> ApiScopeService.STANDARD_SCOPES.contains(invocation.getArgument(1)));
    }

    @Test
    void requireEnabledClientReturnsRegisteredClient() {
        ClientApplication client = client("brightstatus-local");
        when(clientApplicationRepository.findByClientId("brightstatus-local")).thenReturn(Optional.of(client));

        ClientApplication resolved = clientApplicationService.requireEnabledClient("brightstatus-local");

        assertEquals(client, resolved);
    }

    @Test
    void requireEnabledClientRejectsUnknownClient() {
        when(clientApplicationRepository.findByClientId("missing")).thenReturn(Optional.empty());

        assertThrows(ClientNotFoundException.class, () -> clientApplicationService.requireEnabledClient("missing"));
    }

    @Test
    void validateRedirectUriRejectsUnregisteredUri() {
        ClientApplication client = client("brightstatus-local");
        client.addRedirectUri("http://localhost:8081/login/oauth2/code/brightstatus");

        assertThrows(InvalidClientException.class, () ->
                clientApplicationService.validateRedirectUri(client, "http://evil.example/callback"));
    }

    @Test
    void resolveAuthorizedScopesRequiresOpenId() {
        ClientApplication client = client("brightstatus-local");
        client.addScope("openid");
        client.addScope("profile");

        assertThrows(InvalidClientException.class, () ->
                clientApplicationService.resolveAuthorizedScopes(client, "profile"));
    }

    @Test
    void resolveAuthorizedScopesReturnsRequestedScopes() {
        ClientApplication client = client("brightstatus-local");
        client.addScope("openid");
        client.addScope("profile");

        Set<String> scopes = clientApplicationService.resolveAuthorizedScopes(client, "openid profile");

        assertEquals(Set.of("openid", "profile"), scopes);
    }

    @Test
    void registerPublicClientDoesNotIssueSecret() {
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(clientApplicationRepository.existsByClientId("my-app")).thenReturn(false);
        when(clientApplicationRepository.save(any(ClientApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClientRegistrationResult result = clientApplicationService.registerClient(new RegisterClientCommand(
                TENANT_ID,
                "My App",
                false,
                Set.of("http://localhost:3000/callback"),
                Set.of("openid", "profile"),
                null
        ));

        assertEquals("my-app", result.client().getClientId());
        assertNull(result.plainTextSecret());
        assertFalse(result.client().isConfidential());
        assertTrue(result.client().isPkceRequired());
    }

    @Test
    void registerConfidentialClientHashesSecret() {
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(clientApplicationRepository.existsByClientId("server-app")).thenReturn(false);
        when(clientSecretService.generatePlainSecret()).thenReturn("plain-secret-value");
        when(clientSecretService.hash("plain-secret-value")).thenReturn("hashed-secret");
        when(clientApplicationRepository.save(any(ClientApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClientRegistrationResult result = clientApplicationService.registerClient(new RegisterClientCommand(
                TENANT_ID,
                "Server App",
                true,
                Set.of("https://app.example.com/oauth/callback"),
                Set.of("openid"),
                null
        ));

        assertEquals("plain-secret-value", result.plainTextSecret());
        assertTrue(result.client().isConfidential());
        assertEquals("hashed-secret", result.client().getClientSecretHash());
    }

    @Test
    void registerClientRejectsUnknownTenant() {
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.empty());

        assertThrows(TenantNotFoundException.class, () -> clientApplicationService.registerClient(new RegisterClientCommand(
                TENANT_ID,
                "My App",
                false,
                Set.of("http://localhost:3000/callback"),
                Set.of("openid"),
                null
        )));
    }

    @Test
    void updateClientReplacesRedirectUrisAndScopes() {
        ClientApplication existing = client("my-app");
        existing.setTenant(tenant);
        existing.addRedirectUri("http://localhost:3000/old");
        existing.addScope("openid");
        UUID clientId = UUID.randomUUID();
        org.springframework.test.util.ReflectionTestUtils.setField(existing, "id", clientId);

        when(clientApplicationRepository.findByIdAndTenantId(clientId, TENANT_ID)).thenReturn(Optional.of(existing));
        when(clientApplicationRepository.save(existing)).thenReturn(existing);

        ClientApplication updated = clientApplicationService.updateClient(clientId, TENANT_ID, new UpdateClientCommand(
                "Renamed App",
                Set.of("http://localhost:3000/new"),
                Set.of("openid", "email"),
                true,
                null,
                false
        ));

        assertEquals("Renamed App", updated.getName());
        assertEquals(Set.of("http://localhost:3000/new"), updated.getRedirectUris());
        assertEquals(Set.of("openid", "email"), updated.getScopes());
    }

    @Test
    void registerConfidentialClientStoresPublicKey() throws Exception {
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(clientApplicationRepository.existsByClientId("m2m-app")).thenReturn(false);
        when(clientSecretService.generatePlainSecret()).thenReturn("plain-secret-value");
        when(clientSecretService.hash("plain-secret-value")).thenReturn("hashed-secret");
        when(clientApplicationRepository.save(any(ClientApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));

        java.security.KeyPairGenerator generator = java.security.KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        byte[] x509 = generator.generateKeyPair().getPublic().getEncoded();
        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + java.util.Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(x509)
                + "\n-----END PUBLIC KEY-----";

        ClientRegistrationResult result = clientApplicationService.registerClient(new RegisterClientCommand(
                TENANT_ID,
                "M2M App",
                true,
                Set.of("https://app.example.com/oauth/callback"),
                Set.of("openid"),
                pem
        ));

        assertTrue(result.client().isPublicKeyConfigured());
    }

    @Test
    void requireClientSecretRejectsInvalidSecret() {
        ClientApplication client = client("server-app");
        client.setConfidential(true);
        when(clientSecretService.matches("wrong", "hash")).thenReturn(false);
        org.springframework.test.util.ReflectionTestUtils.setField(client, "clientSecretHash", "hash");

        assertThrows(InvalidClientException.class, () ->
                clientApplicationService.requireClientSecret(client, "wrong"));
    }

    private static ClientApplication client(String clientId) {
        ClientApplication client = new ClientApplication(clientId, clientId);
        client.addScope("openid");
        return client;
    }
}
