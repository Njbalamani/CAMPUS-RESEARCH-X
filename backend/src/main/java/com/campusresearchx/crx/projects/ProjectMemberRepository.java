package com.campusresearchx.crx.projects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    List<ProjectMember> findByProjectId(Long projectId);

    Page<ProjectMember> findByResearcherId(Long researcherId, Pageable pageable);

    Optional<ProjectMember> findByProjectIdAndResearcherId(Long projectId, Long researcherId);

    boolean existsByProjectIdAndResearcherId(Long projectId, Long researcherId);

    long countByProjectId(Long projectId);

    long countByResearcherIdAndActiveTrue(Long researcherId);
}
