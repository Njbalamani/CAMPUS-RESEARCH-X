package com.campusresearchx.crx.budgets;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long>, JpaSpecificationExecutor<Budget> {

    boolean existsByProjectId(Long projectId);

    Optional<Budget> findByProjectId(Long projectId);
}
