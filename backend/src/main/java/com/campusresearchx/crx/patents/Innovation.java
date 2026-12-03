package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.InnovationStatus;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "innovations")
public class Innovation extends BaseEntity {

    @Column(nullable = false)
    public String title;

    @Column(length = 5000)
    public String description;

    public String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public InnovationStatus status = InnovationStatus.DISCOVERY;

    public LocalDate registrationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public ResearchProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    public User createdBy;

    @OneToMany(mappedBy = "innovation")
    public List<Patent> patents = new ArrayList<>();
}
