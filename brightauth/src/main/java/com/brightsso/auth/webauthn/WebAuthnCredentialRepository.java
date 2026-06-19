package com.brightsso.auth.webauthn;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebAuthnCredentialRepository extends JpaRepository<WebAuthnCredential, UUID> {

    List<WebAuthnCredential> findAllByUserId(UUID userId);

    Optional<WebAuthnCredential> findByCredentialId(String credentialId);
}
