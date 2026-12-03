package com.campusresearchx.crx.milestones;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.researchers.Researcher;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "milestones")
public class Milestone extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    public ResearchProject project;

    @Column(nullable = false)
    public String title;

    @Column(length = 4000)
    public String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    public Researcher owner;

    public LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public MilestoneStatus status = MilestoneStatus.PENDING;

    public Integer progressPercentage = 0;

    public Long evidenceDocumentId;

    public Instant submittedAt;

    public Instant completedAt;

    @OneToMany(mappedBy = "milestone", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<MilestoneReview> reviews = new ArrayList<>();
}
