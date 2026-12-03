package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface GrantApplicationRepository extends JpaRepository<GrantApplication, Long>, JpaSpecificationExecutor<GrantApplication> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByProjectIdAndOpportunityId(Long projectId, Long opportunityId);

    long countByStatus(ApplicationStatus status);

    @Query("select coalesce(sum(g.approvedAmount), 0) from GrantApplication g where g.status = :status")
    BigDecimal sumApprovedAmountByStatus(@Param("status") ApplicationStatus status);
}
