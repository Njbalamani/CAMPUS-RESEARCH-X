package com.campusresearchx.crx.budgets;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "budget_allocations")
public class BudgetAllocation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    public Budget budget;

    @Column(nullable = false)
    public String category;

    @Column(length = 2000)
    public String description;

    @Column(precision = 19, scale = 2, nullable = false)
    public BigDecimal amount;

    public Instant allocatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "allocated_by_id")
    public User allocatedBy;
}
