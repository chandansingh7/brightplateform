package com.brightsso.auth.token;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @Query("SELECT rt FROM RefreshToken rt JOIN FETCH rt.user u JOIN FETCH u.tenant WHERE rt.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.user.id = :userId AND rt.revoked = false")
    int revokeAllActiveForUser(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < :cutoff OR rt.revoked = true")
    int deleteExpiredOrRevokedBefore(@Param("cutoff") Instant cutoff);

    @Query("""
            SELECT rt FROM RefreshToken rt
            JOIN FETCH rt.user u
            JOIN FETCH u.tenant
            WHERE u.id = :userId AND rt.revoked = false AND rt.expiresAt > :now
            ORDER BY rt.createdAt DESC
            """)
    java.util.List<RefreshToken> findActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
