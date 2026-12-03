package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.DomainEnums.InnovationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InnovationRepository extends JpaRepository<Innovation, Long>, JpaSpecificationExecutor<Innovation> {

    long countByStatus(InnovationStatus status);
}
