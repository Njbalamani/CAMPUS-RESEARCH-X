package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grant_applications", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class GrantApplication extends BaseEntity {

    @Column(nullable = false, length = 40)
    public String code;

    @Column(nullable = false)
    public String title;

    @Column(length = 5000)
    public String summary;

    @Column(precision = 19, scale = 2, nullable = false)
    public BigDecimal requestedAmount;

    @Column(precision = 19, scale = 2)
    public BigDecimal approvedAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ApplicationStatus status = ApplicationStatus.DRAFT;

    public Instant submittedAt;

    public Instant evaluatedAt;

    public Integer evaluationScore;

    @Column(length = 3000)
    public String evaluationComments;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    public ResearchProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opportunity_id")
    public GrantOpportunity opportunity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by_id")
    public User submittedByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluator_id")
    public User evaluatedBy;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<GrantApplicationHistory> history = new ArrayList<>();
}
