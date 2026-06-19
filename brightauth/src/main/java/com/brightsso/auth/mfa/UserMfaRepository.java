package com.brightsso.auth.mfa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserMfaRepository extends JpaRepository<UserMfa, UUID> {

    @Query("SELECT m FROM UserMfa m JOIN FETCH m.user u JOIN FETCH u.tenant WHERE u.id = :userId")
    Optional<UserMfa> findByUserIdWithUser(@Param("userId") UUID userId);
}
