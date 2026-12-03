package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.researchers.Researcher;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "patent_inventors", uniqueConstraints = @UniqueConstraint(columnNames = {"patent_id", "researcher_id"}))
public class PatentInventor extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patent_id", nullable = false)
    public Patent patent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "researcher_id", nullable = false)
    public Researcher researcher;

    @Column(nullable = false)
    public Integer inventorOrder = 1;

    @Column(length = 2000)
    public String contribution;
}
