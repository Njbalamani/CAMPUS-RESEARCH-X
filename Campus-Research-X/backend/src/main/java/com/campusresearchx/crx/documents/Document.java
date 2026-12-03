package com.campusresearchx.crx.documents;

import com.campusresearchx.crx.common.DomainEnums.AccessLevel;
import com.campusresearchx.crx.common.DomainEnums.DocumentCategory;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(nullable = false)
    public String name;

    @Column(name = "original_file_name", nullable = false)
    public String originalFileName;

    @Column(nullable = false)
    public String contentType;

    @Column(nullable = false)
    public long fileSize;

    @Column(name = "storage_path", nullable = false)
    public String storagePath;

    public String checksum;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public DocumentCategory category;

    @Column(name = "entity_type", nullable = false)
    public String entityType;

    @Column(name = "entity_id", nullable = false)
    public String entityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public AccessLevel accessLevel = AccessLevel.INTERNAL;

    @Column(nullable = false)
    public int version = 1;

    @Column(name = "version_group_id", nullable = false)
    public UUID versionGroupId;

    public boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_id")
    public User uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    public Instant uploadedAt;
}
