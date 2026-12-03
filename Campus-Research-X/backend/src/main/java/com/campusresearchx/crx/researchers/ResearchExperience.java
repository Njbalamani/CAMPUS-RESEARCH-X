package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "research_experiences")
public class ResearchExperience extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "researcher_id", nullable = false)
    public Researcher researcher;

    @Column(nullable = false)
    public String employer;

    @Column(nullable = false)
    public String position;

    public LocalDate startDate;

    public LocalDate endDate;

    @Column(length = 2000)
    public String description;
}
