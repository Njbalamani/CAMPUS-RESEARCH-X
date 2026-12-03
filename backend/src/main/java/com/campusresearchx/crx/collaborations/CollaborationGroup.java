package com.campusresearchx.crx.collaborations;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "collaboration_groups")
public class CollaborationGroup extends BaseEntity {

    @Column(nullable = false)
    public String name;

    @Column(length = 3000)
    public String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    public ResearchProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    public User createdBy;

    public boolean active = true;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<CollaborationMember> members = new ArrayList<>();

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<CollaborationActivity> activities = new ArrayList<>();
}
