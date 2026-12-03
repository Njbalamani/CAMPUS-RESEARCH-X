package com.campusresearchx.crx.publications;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationType;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "publications", uniqueConstraints = @UniqueConstraint(columnNames = "doi"))
public class Publication extends BaseEntity {

    @Column(nullable = false)
    public String title;

    @Column(length = 5000)
    public String abstractText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public PublicationType type;

    public String journalName;

    public String conferenceName;

    public String volume;

    public String issue;

    public String pages;

    public String doi;

    public String url;

    public LocalDate publicationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public PublicationStatus status = PublicationStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public ResearchProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by_id")
    public User submittedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_id")
    public User approvedBy;

    public Instant submittedAt;

    public Instant approvedAt;

    @OneToMany(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<PublicationAuthor> authors = new ArrayList<>();

    @OneToMany(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<PublicationHistory> history = new ArrayList<>();
}
