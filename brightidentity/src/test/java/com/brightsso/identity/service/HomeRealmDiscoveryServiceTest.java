package com.brightsso.identity.service;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.repository.IdentityProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeRealmDiscoveryServiceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private IdentityProviderRepository identityProviderRepository;

    @InjectMocks
    private HomeRealmDiscoveryService homeRealmDiscoveryService;

    private Tenant tenant;
    private IdentityProvider provider;

    @BeforeEach
    void setUp() {
        tenant = new Tenant("Default", "default");
        ReflectionTestUtils.setField(tenant, "id", TENANT_ID);
        provider = new IdentityProvider(tenant, "Azure AD", IdentityProviderType.OIDC, "{}");
        ReflectionTestUtils.setField(provider, "id", UUID.fromString("33333333-3333-3333-3333-333333333333"));
        provider.replaceEmailDomains(Set.of("acme.com"));
    }

    @Test
    void extractEmailDomainReturnsLowercaseDomain() {
        assertEquals("acme.com", HomeRealmDiscoveryService.extractEmailDomain("User@Acme.COM"));
        assertNull(HomeRealmDiscoveryService.extractEmailDomain("invalid"));
    }

    @Test
    void resolveProviderReturnsMatchingIdp() {
        when(identityProviderRepository.findEnabledByTenantIdAndEmailDomain(TENANT_ID, "acme.com"))
                .thenReturn(List.of(provider));

        Optional<HomeRealmDiscoveryService.IdentityProviderHint> hint =
                homeRealmDiscoveryService.resolveProvider(TENANT_ID, "dev@acme.com");

        assertTrue(hint.isPresent());
        assertEquals("Azure AD", hint.get().name());
        assertEquals("/login/external/" + provider.getId(), hint.get().loginPath());
    }

    @Test
    void parseEmailDomainsNormalizesInput() {
        assertEquals(Set.of("acme.com", "subsidiary.com"),
                IdentityProviderService.parseEmailDomains("Acme.com, subsidiary.com"));
    }
}
