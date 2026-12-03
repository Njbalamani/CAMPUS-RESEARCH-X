package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.budgets.Budget;
import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.DisbursementStatus;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "funding_disbursements", uniqueConstraints = @UniqueConstraint(columnNames = "reference"))
public class FundingDisbursement extends BaseEntity {

    @Column(nullable = false, length = 60)
    public String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    public Budget budget;

    @Column(precision = 19, scale = 2, nullable = false)
    public BigDecimal amount;

    public LocalDate scheduledDate;

    public LocalDate paidDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public DisbursementStatus status = DisbursementStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_id")
    public User approvedBy;

    public Instant approvedAt;

    @Column(length = 2000)
    public String remarks;
}
