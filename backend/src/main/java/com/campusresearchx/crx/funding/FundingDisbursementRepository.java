package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.common.DomainEnums.DisbursementStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FundingDisbursementRepository extends JpaRepository<FundingDisbursement, Long> {

    List<FundingDisbursement> findByBudgetIdOrderByCreatedAtDesc(Long budgetId);

    boolean existsByReferenceIgnoreCase(String reference);
}
