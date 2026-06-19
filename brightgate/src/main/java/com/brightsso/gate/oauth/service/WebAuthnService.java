package com.brightsso.gate.oauth.service;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.webauthn.WebAuthnCredential;
import com.brightsso.auth.webauthn.WebAuthnCredentialRepository;
import com.brightsso.auth.webauthn.WebAuthnSession;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.UserService;
import com.webauthn4j.WebAuthnManager;
import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.credential.CredentialRecordImpl;
import com.webauthn4j.data.AuthenticationData;
import com.webauthn4j.data.AuthenticationParameters;
import com.webauthn4j.data.PublicKeyCredentialCreationOptions;
import com.webauthn4j.data.PublicKeyCredentialParameters;
import com.webauthn4j.data.PublicKeyCredentialRequestOptions;
import com.webauthn4j.data.PublicKeyCredentialRpEntity;
import com.webauthn4j.data.PublicKeyCredentialType;
import com.webauthn4j.data.PublicKeyCredentialUserEntity;
import com.webauthn4j.data.RegistrationData;
import com.webauthn4j.data.RegistrationParameters;
import com.webauthn4j.data.AuthenticatorTransport;
import com.webauthn4j.data.UserVerificationRequirement;
import com.webauthn4j.data.attestation.AttestationObject;
import com.webauthn4j.data.attestation.statement.COSEAlgorithmIdentifier;
import com.webauthn4j.data.client.CollectedClientData;
import com.webauthn4j.data.client.Origin;
import com.webauthn4j.data.client.challenge.Challenge;
import com.webauthn4j.data.client.challenge.DefaultChallenge;
import com.webauthn4j.server.ServerProperty;
import com.webauthn4j.util.Base64UrlUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class WebAuthnService {

    private final WebAuthnManager webAuthnManager = WebAuthnManager.createNonStrictWebAuthnManager();
    private final ObjectConverter objectConverter = new ObjectConverter();
    private final WebAuthnCredentialRepository credentialRepository;
    private final UserRepository userRepository;
    private final AuthProperties authProperties;
    private final AuditLogService auditLogService;

    public WebAuthnService(
            WebAuthnCredentialRepository credentialRepository,
            UserRepository userRepository,
            AuthProperties authProperties,
            AuditLogService auditLogService
    ) {
        this.credentialRepository = credentialRepository;
        this.userRepository = userRepository;
        this.authProperties = authProperties;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PublicKeyCredentialCreationOptions beginRegistration(UUID userId, HttpSession session) {
        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        Challenge challenge = new DefaultChallenge();
        session.setAttribute(WebAuthnSession.CHALLENGE, Base64UrlUtil.encodeToString(challenge.getValue()));
        session.setAttribute(WebAuthnSession.USER_ID, userId.toString());

        return new PublicKeyCredentialCreationOptions(
                new PublicKeyCredentialRpEntity(resolveRpId(), "BrightGate"),
                new PublicKeyCredentialUserEntity(
                        userId.toString().getBytes(StandardCharsets.UTF_8),
                        user.getEmail(),
                        user.getDisplayName()
                ),
                challenge,
                List.of(
                        new PublicKeyCredentialParameters(PublicKeyCredentialType.PUBLIC_KEY, COSEAlgorithmIdentifier.ES256),
                        new PublicKeyCredentialParameters(PublicKeyCredentialType.PUBLIC_KEY, COSEAlgorithmIdentifier.RS256)
                )
        );
    }

    @Transactional
    public void finishRegistration(
            HttpSession session,
            String registrationResponseJson,
            String nickname,
            AuditContext auditContext
    ) {
        UUID userId = requireSessionUserId(session);
        Challenge challenge = requireSessionChallenge(session);

        RegistrationData registrationData = webAuthnManager.parseRegistrationResponseJSON(registrationResponseJson);
        RegistrationParameters registrationParameters = new RegistrationParameters(
                serverProperty(challenge),
                null,
                false,
                true
        );
        webAuthnManager.verify(registrationData, registrationParameters);

        CredentialRecordImpl credentialRecord = new CredentialRecordImpl(
                registrationData.getAttestationObject(),
                registrationData.getCollectedClientData(),
                registrationData.getClientExtensions(),
                registrationData.getTransports()
        );

        String credentialId = Base64UrlUtil.encodeToString(
                credentialRecord.getAttestedCredentialData().getCredentialId()
        );
        String transports = registrationData.getTransports().stream()
                .map(AuthenticatorTransport::getValue)
                .collect(Collectors.joining(","));

        credentialRepository.save(new WebAuthnCredential(
                userId,
                credentialId,
                Base64UrlUtil.encodeToString(registrationData.getAttestationObjectBytes()),
                objectConverter.getJsonConverter().writeValueAsString(registrationData.getCollectedClientData()),
                transports,
                registrationData.getAttestationObject().getAuthenticatorData().getSignCount(),
                nickname
        ));

        clearSession(session);
        auditLogService.record(
                auditContext,
                AuditAction.USER_WEBAUTHN_REGISTERED,
                "user",
                userId.toString(),
                "WebAuthn credential registered"
        );
    }

    @Transactional(readOnly = true)
    public PublicKeyCredentialRequestOptions beginAuthentication(String email, HttpSession session) {
        String normalizedEmail = UserService.normalizeEmail(email);
        User user = userRepository.findByTenantIdAndEmail(DefaultTenant.ID, normalizedEmail)
                .orElseThrow(InvalidCredentialsException::new);

        List<WebAuthnCredential> credentials = credentialRepository.findAllByUserId(user.getId());
        if (credentials.isEmpty()) {
            throw new InvalidCredentialsException();
        }

        Challenge challenge = new DefaultChallenge();
        session.setAttribute(WebAuthnSession.CHALLENGE, Base64UrlUtil.encodeToString(challenge.getValue()));
        session.setAttribute(WebAuthnSession.USER_ID, user.getId().toString());

        return new PublicKeyCredentialRequestOptions(
                challenge,
                authProperties.getAccessTokenTtl().toMillis(),
                resolveRpId(),
                credentials.stream()
                        .map(credential -> new com.webauthn4j.data.PublicKeyCredentialDescriptor(
                                PublicKeyCredentialType.PUBLIC_KEY,
                                Base64UrlUtil.decode(credential.getCredentialId()),
                                Set.of()
                        ))
                        .toList(),
                UserVerificationRequirement.PREFERRED,
                null
        );
    }

    @Transactional
    public User finishAuthentication(
            HttpSession session,
            String authenticationResponseJson,
            AuditContext auditContext
    ) {
        UUID userId = requireSessionUserId(session);
        Challenge challenge = requireSessionChallenge(session);

        AuthenticationData authenticationData = webAuthnManager.parseAuthenticationResponseJSON(authenticationResponseJson);
        String credentialId = Base64UrlUtil.encodeToString(authenticationData.getCredentialId());
        WebAuthnCredential storedCredential = credentialRepository.findByCredentialId(credentialId)
                .filter(credential -> credential.getUserId().equals(userId))
                .orElseThrow(InvalidCredentialsException::new);

        AttestationObject attestationObject = objectConverter.getCborConverter().readValue(
                Base64UrlUtil.decode(storedCredential.getAttestationObjectBase64()),
                AttestationObject.class
        );
        CollectedClientData collectedClientData = objectConverter.getJsonConverter().readValue(
                storedCredential.getClientDataJsonBase64(),
                CollectedClientData.class
        );
        CredentialRecordImpl credentialRecord = new CredentialRecordImpl(
                attestationObject,
                collectedClientData,
                null,
                parseTransports(storedCredential.getTransports())
        );

        AuthenticationParameters authenticationParameters = new AuthenticationParameters(
                serverProperty(challenge),
                credentialRecord,
                null,
                false,
                true
        );
        webAuthnManager.verify(authenticationData, authenticationParameters);

        storedCredential.setSignatureCount(authenticationData.getAuthenticatorData().getSignCount());
        storedCredential.setLastUsedAt(Instant.now());
        credentialRepository.save(storedCredential);

        User user = userRepository.findByIdWithTenant(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        clearSession(session);
        auditLogService.record(
                auditContext,
                AuditAction.USER_WEBAUTHN_AUTHENTICATED,
                "user",
                userId.toString(),
                "WebAuthn authentication succeeded"
        );
        return user;
    }

    @Transactional(readOnly = true)
    public List<WebAuthnCredential> listCredentials(UUID userId) {
        return credentialRepository.findAllByUserId(userId);
    }

    private ServerProperty serverProperty(Challenge challenge) {
        return new ServerProperty(
                Origin.create(authProperties.getIssuer().toString()),
                resolveRpId(),
                challenge,
                null
        );
    }

    private String resolveRpId() {
        String host = authProperties.getIssuer().getHost();
        if (host == null || host.isBlank()) {
            return "localhost";
        }
        return host;
    }

    private static Set<AuthenticatorTransport> parseTransports(String transports) {
        if (transports == null || transports.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(transports.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(AuthenticatorTransport::create)
                .collect(Collectors.toSet());
    }

    private static UUID requireSessionUserId(HttpSession session) {
        Object value = session.getAttribute(WebAuthnSession.USER_ID);
        if (!(value instanceof String userId) || userId.isBlank()) {
            throw new InvalidCredentialsException();
        }
        return UUID.fromString(userId);
    }

    private static Challenge requireSessionChallenge(HttpSession session) {
        Object value = session.getAttribute(WebAuthnSession.CHALLENGE);
        if (!(value instanceof String encoded) || encoded.isBlank()) {
            throw new InvalidCredentialsException();
        }
        return new DefaultChallenge(Base64UrlUtil.decode(encoded));
    }

    private static void clearSession(HttpSession session) {
        session.removeAttribute(WebAuthnSession.CHALLENGE);
        session.removeAttribute(WebAuthnSession.USER_ID);
    }
}
