package com.campusresearchx.crx.documents;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID>, JpaSpecificationExecutor<Document> {

    List<Document> findByVersionGroupIdOrderByVersionDesc(UUID versionGroupId);

    List<Document> findByEntityTypeAndEntityIdAndActiveTrue(String entityType, String entityId);
}
