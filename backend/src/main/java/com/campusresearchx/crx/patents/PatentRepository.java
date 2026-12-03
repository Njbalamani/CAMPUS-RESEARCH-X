package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;

public interface PatentRepository extends JpaRepository<Patent, Long>, JpaSpecificationExecutor<Patent> {

    boolean existsByApplicationNumberIgnoreCase(String applicationNumber);

    long countByStatus(PatentStatus status);

    List<Patent> findByExpiryDateBetweenAndStatusNotIn(LocalDate from, LocalDate to, List<PatentStatus> statuses);
}
