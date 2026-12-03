package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.DomainEnums.OpportunityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface GrantOpportunityRepository extends JpaRepository<GrantOpportunity, Long>, JpaSpecificationExecutor<GrantOpportunity> {

    boolean existsByCodeIgnoreCase(String code);

    long countByStatus(OpportunityStatus status);
}
