package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.OpportunityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "grant_opportunities", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class GrantOpportunity extends BaseEntity {

    @Column(nullable = false, length = 40)
    public String code;

    @Column(nullable = false)
    public String title;

    @Column(nullable = false)
    public String fundingOrganization;

    @Column(length = 4000)
    public String description;

    @Column(length = 3000)
    public String eligibility;

    @Column(precision = 19, scale = 2)
    public BigDecimal totalFundingAvailable;

    @Column(length = 3)
    public String currency = "USD";

    public LocalDate openingDate;

    public LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public OpportunityStatus status = OpportunityStatus.OPEN;

    public String websiteUrl;

    public String contactEmail;
}
