package com.brightsso.identity.service;

import com.brightsso.identity.domain.ApiScope;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.InvalidClientException;
import com.brightsso.identity.repository.ApiScopeRepository;
import com.brightsso.identity.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiScopeServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private ApiScopeRepository apiScopeRepository;

    @Mock
    private TenantRepository tenantRepository;

    @InjectMocks
    private ApiScopeService apiScopeService;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = new Tenant("Default", "default");
        ReflectionTestUtils.setField(tenant, "id", TENANT_ID);
    }

    @Test
    void createNormalizesCustomScope() {
        when(tenantRepository.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(apiScopeRepository.existsByTenantIdAndScopeName(TENANT_ID, "orders:read")).thenReturn(false);
        when(apiScopeRepository.save(any(ApiScope.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApiScope scope = apiScopeService.create(TENANT_ID, "Orders:Read", "Read orders");

        assertEquals("orders:read", scope.getScopeName());
        assertEquals("Read orders", scope.getDescription());
    }

    @Test
    void createRejectsStandardScope() {
        assertThrows(InvalidClientException.class, () -> apiScopeService.create(TENANT_ID, "profile", null));
    }

    @Test
    void isScopeAllowedForTenantIncludesStandardAndCustomScopes() {
        when(apiScopeRepository.findByTenantIdAndScopeName(TENANT_ID, "orders:read"))
                .thenReturn(Optional.of(new ApiScope(tenant, "orders:read", null)));

        assertTrue(apiScopeService.isScopeAllowedForTenant(TENANT_ID, "openid"));
        assertTrue(apiScopeService.isScopeAllowedForTenant(TENANT_ID, "orders:read"));
    }

    @Test
    void allowedScopesForTenantReturnsUnion() {
        when(apiScopeRepository.findAllByTenantIdOrderByScopeNameAsc(TENANT_ID))
                .thenReturn(java.util.List.of(new ApiScope(tenant, "orders:read", null)));

        Set<String> allowed = apiScopeService.allowedScopesForTenant(TENANT_ID);

        assertEquals(Set.of("openid", "profile", "email", "orders:read"), allowed);
    }

    @Test
    void deleteRemovesScope() {
        UUID scopeId = UUID.randomUUID();
        ApiScope scope = new ApiScope(tenant, "orders:read", null);
        ReflectionTestUtils.setField(scope, "id", scopeId);
        when(apiScopeRepository.findByIdAndTenantId(scopeId, TENANT_ID)).thenReturn(Optional.of(scope));

        apiScopeService.delete(scopeId, TENANT_ID);

        verify(apiScopeRepository).delete(scope);
    }
}
