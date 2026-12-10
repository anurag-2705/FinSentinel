package com.finsentinel.user.repository;

import com.finsentinel.user.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Query("SELECT rt.user.id FROM RefreshToken rt WHERE rt.tokenHash = :tokenHash")
    Optional<UUID> findUserIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT rt FROM RefreshToken rt WHERE rt.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            WITH RECURSIVE token_chain(id, replaced_by_token_id) AS (
                SELECT id, replaced_by_token_id
                FROM refresh_tokens
                WHERE id = :tokenId

                UNION

                SELECT next_token.id, next_token.replaced_by_token_id
                FROM refresh_tokens next_token
                JOIN token_chain previous_token
                    ON next_token.id = previous_token.replaced_by_token_id
            )
            UPDATE refresh_tokens
            SET revoked_at = CURRENT_TIMESTAMP
            WHERE id IN (SELECT id FROM token_chain)
              AND revoked_at IS NULL
            """, nativeQuery = true)
    int revokeTokenFamily(@Param("tokenId") UUID tokenId);
}