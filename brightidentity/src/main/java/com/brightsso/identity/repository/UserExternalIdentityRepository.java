package com.brightsso.identity.repository;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.UserExternalIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserExternalIdentityRepository extends JpaRepository<UserExternalIdentity, UUID> {

    Optional<UserExternalIdentity> findByIdentityProviderAndExternalSubject(
            IdentityProvider identityProvider,
            String externalSubject
    );
}
