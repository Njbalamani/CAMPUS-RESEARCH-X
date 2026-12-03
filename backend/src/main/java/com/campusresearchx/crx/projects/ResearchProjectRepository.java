package com.campusresearchx.crx.projects;

import com.campusresearchx.crx.common.DomainEnums.ProjectCategory;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ResearchProjectRepository extends JpaRepository<ResearchProject, Long>, JpaSpecificationExecutor<ResearchProject> {

    boolean existsByCodeIgnoreCase(String code);

    long countByStatus(ProjectStatus status);

    long countByDepartmentId(Long departmentId);

    long countByCategory(ProjectCategory category);

    Page<ResearchProject> findByPrincipalInvestigatorId(Long researcherId, Pageable pageable);
}
