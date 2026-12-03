package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.common.DomainEnums.ExpenseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByBudgetIdOrderByCreatedAtDesc(Long budgetId);

    long countByStatus(ExpenseStatus status);
}
