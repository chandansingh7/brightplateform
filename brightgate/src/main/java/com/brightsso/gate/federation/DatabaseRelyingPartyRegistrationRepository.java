package com.brightsso.gate.federation;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.federation.SamlProviderConfig;
import com.brightsso.identity.service.IdentityProviderService;
import org.springframework.security.saml2.core.Saml2X509Credential;
import org.springframework.security.saml2.provider.service.registration.RelyingPartyRegistration;
import org.springframework.security.saml2.provider.service.registration.RelyingPartyRegistrationRepository;
import org.springframework.security.saml2.provider.service.registration.RelyingPartyRegistrations;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.UUID;

@Component
public class DatabaseRelyingPartyRegistrationRepository implements RelyingPartyRegistrationRepository {

    private final IdentityProviderService identityProviderService;
    private final AuthProperties authProperties;

    public DatabaseRelyingPartyRegistrationRepository(
            IdentityProviderService identityProviderService,
            AuthProperties authProperties
    ) {
        this.identityProviderService = identityProviderService;
        this.authProperties = authProperties;
    }

    @Override
    public RelyingPartyRegistration findByRegistrationId(String registrationId) {
        UUID providerId = UUID.fromString(registrationId);
        IdentityProvider provider = identityProviderService.getEnabledById(providerId);
        if (provider.getProviderType() != IdentityProviderType.SAML) {
            return null;
        }

        SamlProviderConfig config = identityProviderService.samlConfig(provider);
        String baseUrl = authProperties.getIssuer().toString().replaceAll("/$", "");

        if (config.metadataUrl() != null && !config.metadataUrl().isBlank()) {
            return RelyingPartyRegistrations.fromMetadataLocation(config.metadataUrl())
                    .registrationId(registrationId)
                    .entityId(baseUrl + "/saml2/service-provider/" + registrationId)
                    .assertionConsumerServiceLocation(baseUrl + "/login/saml2/sso/" + registrationId)
                    .build();
        }

        return RelyingPartyRegistration.withRegistrationId(registrationId)
                .entityId(baseUrl + "/saml2/service-provider/" + registrationId)
                .assertionConsumerServiceLocation(baseUrl + "/login/saml2/sso/" + registrationId)
                .assertingPartyMetadata(party -> party
                        .entityId(config.entityId())
                        .singleSignOnServiceLocation(config.ssoUrl())
                        .verificationX509Credentials(credentials -> credentials.add(
                                verificationCredential(config.certificatePem())
                        ))
                )
                .build();
    }

    private static Saml2X509Credential verificationCredential(String pem) {
        try {
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            X509Certificate certificate = (X509Certificate) factory.generateCertificate(
                    new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8))
            );
            return new Saml2X509Credential(certificate, Saml2X509Credential.Saml2X509CredentialType.VERIFICATION);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid SAML certificate PEM", ex);
        }
    }
}
