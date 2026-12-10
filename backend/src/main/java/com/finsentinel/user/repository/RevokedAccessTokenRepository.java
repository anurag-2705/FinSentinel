package com.finsentinel.user.repository;

import com.finsentinel.user.entity.RevokedAccessToken;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedAccessTokenRepository
        extends JpaRepository<RevokedAccessToken, String> {

    boolean existsByJti(String jti);
}