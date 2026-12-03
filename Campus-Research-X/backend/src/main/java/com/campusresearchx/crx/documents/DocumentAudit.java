package com.campusresearchx.crx.documents;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "document_audit")
public class DocumentAudit extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    public Document document;

    @Column(nullable = false)
    public String action;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    public User actor;

    @Column(length = 2000)
    public String details;

    @Column(nullable = false)
    public Instant occurredAt;
}
