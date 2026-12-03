package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "patents", uniqueConstraints = @UniqueConstraint(columnNames = "application_number"))
public class Patent extends BaseEntity {

    @Column(name = "application_number", nullable = false, length = 60)
    public String applicationNumber;

    @Column(nullable = false)
    public String title;

    @Column(length = 5000)
    public String abstractText;

    public String jurisdiction;

    public String patentOffice;

    public LocalDate filingDate;

    public LocalDate grantDate;

    public LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public PatentStatus status = PatentStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innovation_id", nullable = false)
    public Innovation innovation;

    @OneToMany(mappedBy = "patent", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<PatentInventor> inventors = new ArrayList<>();
}
