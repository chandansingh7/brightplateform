package com.brightsso.auth.oauth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AuthorizationCodeRepository extends JpaRepository<AuthorizationCode, UUID> {

    @Query("SELECT ac FROM AuthorizationCode ac JOIN FETCH ac.user u JOIN FETCH u.tenant WHERE ac.codeHash = :codeHash")
    Optional<AuthorizationCode> findByCodeHashWithUser(@Param("codeHash") String codeHash);
}
