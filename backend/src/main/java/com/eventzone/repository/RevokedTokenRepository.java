package com.eventzone.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.eventzone.entity.RevokedToken;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {
	
    @Modifying
    @Query(value = """
            INSERT INTO revoked_tokens (token_id, expires_at)
            SELECT :id, :expiry
            WHERE NOT EXISTS (SELECT 1 FROM revoked_tokens WHERE token_id = :id)
            """, nativeQuery = true)
    void revoke(String id, Instant expiry);

    @Modifying
    @Query("delete from RevokedToken token where token.expiresAt < :now")
    void deleteExpired(Instant now);
}
