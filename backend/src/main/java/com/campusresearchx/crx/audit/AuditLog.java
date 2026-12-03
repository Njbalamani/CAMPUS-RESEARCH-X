package com.campusresearchx.crx.audit;

import com.campusresearchx.crx.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLog extends BaseEntity {

    @Column(nullable = false)
    public String entityType;

    public String entityId;

    @Column(nullable = false)
    public String action;

    public String actorEmail;

    @Column(length = 4000)
    public String details;

    public String ipAddress;

    @Column(nullable = false)
    public Instant occurredAt;
}
