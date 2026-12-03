package com.campusresearchx.crx.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByUserEmail(String email);

    long deleteByExpiresAtBefore(Instant cutoff);

    long deleteByRevokedTrueAndRevokedAtBefore(Instant cutoff);
}
