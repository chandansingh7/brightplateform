package com.brightsso.identity.service;

import com.brightsso.identity.domain.ScimBearerToken;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.repository.ScimBearerTokenRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.security.SecureTokenHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScimBearerTokenServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private ScimBearerTokenRepository scimBearerTokenRepository;

    @Mock
    private TenantRepository tenantRepository;

    @InjectMocks
    private ScimBearerTokenService scimBearerTokenService;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = new Tenant("Default", "default");
        ReflectionTestUtils.setField(tenant, "id", TENANT_ID);
    }

    @Test
    void issueStoresHashedToken() {
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(scimBearerTokenRepository.save(any(ScimBearerToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ScimBearerTokenService.IssuedScimToken issued = scimBearerTokenService.issue(TENANT_ID, "Entra prod");

        ArgumentCaptor<ScimBearerToken> captor = ArgumentCaptor.forClass(ScimBearerToken.class);
        verify(scimBearerTokenRepository).save(captor.capture());
        assertEquals(SecureTokenHasher.hash(issued.plainTextToken()), captor.getValue().getTokenHash());
        assertEquals("Entra prod", captor.getValue().getName());
    }

    @Test
    void authenticateReturnsTenantIdForValidToken() {
        String plain = SecureTokenHasher.generateToken();
        ScimBearerToken token = new ScimBearerToken(tenant, "Entra", SecureTokenHasher.hash(plain));
        when(scimBearerTokenRepository.findActiveByTokenHash(SecureTokenHasher.hash(plain)))
                .thenReturn(Optional.of(token));
        when(scimBearerTokenRepository.save(token)).thenReturn(token);

        Optional<UUID> tenantId = scimBearerTokenService.authenticate(plain);

        assertTrue(tenantId.isPresent());
        assertEquals(TENANT_ID, tenantId.get());
    }
}
