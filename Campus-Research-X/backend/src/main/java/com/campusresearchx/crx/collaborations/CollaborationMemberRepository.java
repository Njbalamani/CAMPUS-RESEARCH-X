package com.campusresearchx.crx.collaborations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CollaborationMemberRepository extends JpaRepository<CollaborationMember, Long> {

    List<CollaborationMember> findByGroupId(Long groupId);

    boolean existsByGroupIdAndResearcherId(Long groupId, Long researcherId);
}
