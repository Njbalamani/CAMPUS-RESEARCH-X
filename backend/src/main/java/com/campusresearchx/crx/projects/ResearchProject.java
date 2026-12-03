package com.campusresearchx.crx.projects;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.ProjectCategory;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.departments.Department;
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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "research_projects", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class ResearchProject extends BaseEntity {

    @Column(nullable = false, length = 40)
    public String code;

    @Column(nullable = false)
    public String title;

    @Column(length = 6000)
    public String abstractText;

    @Column(length = 6000)
    public String objectives;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ProjectCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ProjectStatus status = ProjectStatus.DRAFT;

    public LocalDate startDate;

    public LocalDate endDate;

    public Instant approvalDate;

    public Instant completedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "principal_investigator_id", nullable = false)
    public Researcher principalInvestigator;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    public Department department;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<ProjectMember> members = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<ProjectApproval> approvals = new ArrayList<>();
}
