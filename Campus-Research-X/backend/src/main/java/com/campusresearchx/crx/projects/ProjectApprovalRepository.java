package com.campusresearchx.crx.projects;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectApprovalRepository extends JpaRepository<ProjectApproval, Long> {

    List<ProjectApproval> findByProjectIdOrderByDecidedAtDesc(Long projectId);
}
