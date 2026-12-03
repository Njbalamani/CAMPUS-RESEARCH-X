package com.campusresearchx.crx.collaborations;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.researchers.Researcher;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "collaboration_members", uniqueConstraints = @UniqueConstraint(columnNames = {"group_id", "researcher_id"}))
public class CollaborationMember extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    public CollaborationGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "researcher_id", nullable = false)
    public Researcher researcher;

    @Column(nullable = false)
    public String role;

    @Column(length = 2000)
    public String responsibility;

    @Column(nullable = false)
    public String invitationStatus = "INVITED";

    public LocalDate joinedAt;

    public boolean active = true;
}
