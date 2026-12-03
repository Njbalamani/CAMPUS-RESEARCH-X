package com.campusresearchx.crx.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class TokenMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(TokenMaintenanceScheduler.class);
    private static final long REVOKED_RETENTION_DAYS = 30;

    private final RefreshTokenRepository refreshTokenRepository;

    public TokenMaintenanceScheduler(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Scheduled(cron = "${app.tokens.maintenance-cron:0 0 3 * * *}")
    @Transactional
    public void removeStaleTokens() {
        Instant now = Instant.now();
        long expired = refreshTokenRepository.deleteByExpiresAtBefore(now);
        long revoked = refreshTokenRepository.deleteByRevokedTrueAndRevokedAtBefore(now.minus(REVOKED_RETENTION_DAYS, ChronoUnit.DAYS));
        log.info("Refresh token maintenance removed {} expired token(s) and {} revoked token(s) older than {} days",
                expired, revoked, REVOKED_RETENTION_DAYS);
    }
}
