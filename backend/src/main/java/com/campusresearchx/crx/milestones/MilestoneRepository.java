package com.campusresearchx.crx.milestones;

import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;

public interface MilestoneRepository extends JpaRepository<Milestone, Long>, JpaSpecificationExecutor<Milestone> {

    List<Milestone> findByDueDateBeforeAndStatusNotIn(LocalDate date, List<MilestoneStatus> statuses);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, MilestoneStatus status);

    List<Milestone> findByProjectIdOrderByDueDateAsc(Long projectId);
}
