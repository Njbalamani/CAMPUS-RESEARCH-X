package com.campusresearchx.crx.budgets;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.BudgetStatus;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "budgets")
public class Budget extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    public ResearchProject project;

    @Column(precision = 19, scale = 2, nullable = false)
    public BigDecimal totalAmount;

    @Column(precision = 19, scale = 2, nullable = false)
    public BigDecimal allocatedAmount = BigDecimal.ZERO;

    @Column(length = 3)
    public String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public BudgetStatus status = BudgetStatus.DRAFT;

    @Column(length = 2000)
    public String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_id")
    public User approvedBy;

    public Instant approvedAt;

    @OneToMany(mappedBy = "budget", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<BudgetAllocation> allocations = new ArrayList<>();
}
