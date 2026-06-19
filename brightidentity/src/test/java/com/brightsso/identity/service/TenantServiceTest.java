package com.brightsso.identity.service;

import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.DuplicateResourceException;
import com.brightsso.identity.repository.TenantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock
    private TenantRepository tenantRepository;

    @InjectMocks
    private TenantService tenantService;

    @Test
    void createTenantPersistsNewTenant() {
        when(tenantRepository.findBySlug("acme")).thenReturn(Optional.empty());
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Tenant tenant = tenantService.createTenant(new CreateTenantCommand("Acme Corp", "acme"));

        assertEquals("Acme Corp", tenant.getName());
        assertEquals("acme", tenant.getSlug());
        verify(tenantRepository).save(any(Tenant.class));
    }

    @Test
    void createTenantRejectsDuplicateSlug() {
        Tenant existing = new Tenant("Existing", "acme");
        when(tenantRepository.findBySlug("acme")).thenReturn(Optional.of(existing));

        assertThrows(DuplicateResourceException.class,
                () -> tenantService.createTenant(new CreateTenantCommand("Acme", "acme")));
    }
}
