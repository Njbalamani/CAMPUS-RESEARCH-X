package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "research_qualifications")
public class ResearchQualification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "researcher_id", nullable = false)
    public Researcher researcher;

    @Column(nullable = false)
    public String degree;

    @Column(nullable = false)
    public String institution;

    public String fieldOfStudy;

    public Integer startYear;

    public Integer endYear;

    public String grade;
}
