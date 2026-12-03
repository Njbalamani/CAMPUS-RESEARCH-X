package com.campusresearchx.crx.documents;

import com.campusresearchx.crx.common.DomainEnums.AccessLevel;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.DocumentCategory;

import java.time.Instant;
import java.util.UUID;

public final class DocumentDtos {

    private DocumentDtos() {
    }

    public record View(UUID id, String name, String originalFileName, String contentType, long fileSize,
                       DocumentCategory category, String entityType, String entityId, AccessLevel accessLevel,
                       int version, UUID versionGroupId, boolean active, String uploadedByEmail, Instant uploadedAt,
                       String downloadUrl) {
    }

    public record AuditView(Long id, String action, String actorEmail, String details, Instant occurredAt) {
    }

    public static View from(Document document) {
        return new View(document.id, document.name, document.originalFileName, document.contentType, document.fileSize,
                document.category, document.entityType, document.entityId, document.accessLevel, document.version,
                document.versionGroupId, document.active, document.uploadedBy == null ? "system" : document.uploadedBy.email,
                document.uploadedAt, "/api/documents/" + document.id + "/download");
    }

    public static AuditView fromAudit(DocumentAudit audit) {
        return new AuditView(audit.id, audit.action, audit.actor == null ? "system" : audit.actor.email,
                audit.details, audit.occurredAt);
    }

    public static String auditAction(AuditAction action) {
        return action.name();
    }
}
