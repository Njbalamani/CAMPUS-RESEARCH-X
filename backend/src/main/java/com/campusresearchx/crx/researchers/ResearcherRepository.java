package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ResearcherRepository extends JpaRepository<Researcher, Long>, JpaSpecificationExecutor<Researcher> {

    Optional<Researcher> findByEmailIgnoreCase(String email);

    Optional<Researcher> findByUserId(Long userId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmployeeIdIgnoreCase(String employeeId);

    long countByDepartmentId(Long departmentId);

    long countByStatus(ResearcherStatus status);
}
