package com.campusresearchx.crx.publications;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "publication_history")
public class PublicationHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publication_id", nullable = false)
    public Publication publication;

    @Enumerated(EnumType.STRING)
    public PublicationStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public PublicationStatus toStatus;

    @Column(nullable = false)
    public String action;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    public User actor;

    @Column(length = 2000)
    public String comments;

    @Column(nullable = false)
    public Instant occurredAt;
}
