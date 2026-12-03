package com.campusresearchx.crx.collaborations;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "collaboration_activities")
public class CollaborationActivity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    public CollaborationGroup group;

    @Column(nullable = false)
    public String title;

    @Column(length = 3000)
    public String description;

    public LocalDate activityDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    public User createdBy;
}
