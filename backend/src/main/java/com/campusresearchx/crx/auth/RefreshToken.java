package com.campusresearchx.crx.auth;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "refresh_tokens", uniqueConstraints = @UniqueConstraint(columnNames = "token_hash"))
public class RefreshToken extends BaseEntity {

    @Column(name = "token_hash", nullable = false)
    public String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    public User user;

    @Column(nullable = false)
    public Instant expiresAt;

    public boolean revoked;

    public Instant revokedAt;

    @Column(length = 200)
    public String userAgent;

    public String ipAddress;
}
