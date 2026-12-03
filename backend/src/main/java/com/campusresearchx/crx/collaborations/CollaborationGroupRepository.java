package com.campusresearchx.crx.collaborations;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CollaborationGroupRepository extends JpaRepository<CollaborationGroup, Long>, JpaSpecificationExecutor<CollaborationGroup> {
}
