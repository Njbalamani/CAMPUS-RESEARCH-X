package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.budgets.Budget;
import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.ExpenseStatus;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "expenses")
public class Expense extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    public Budget budget;

    @Column(nullable = false)
    public String category;

    @Column(nullable = false)
    public String description;

    @Column(precision = 19, scale = 2, nullable = false)
    public BigDecimal amount;

    public LocalDate expenseDate;

    public Long receiptDocumentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ExpenseStatus status = ExpenseStatus.SUBMITTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by_id")
    public User submittedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_id")
    public User approvedBy;

    public Instant approvedAt;

    @Column(length = 2000)
    public String remarks;
}
