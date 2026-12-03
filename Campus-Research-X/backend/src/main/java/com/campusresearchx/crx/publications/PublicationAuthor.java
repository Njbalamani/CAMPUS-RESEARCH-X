package com.campusresearchx.crx.publications;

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
@Table(name = "publication_authors", uniqueConstraints = @UniqueConstraint(columnNames = {"publication_id", "researcher_id"}))
public class PublicationAuthor extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publication_id", nullable = false)
    public Publication publication;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "researcher_id", nullable = false)
    public Researcher researcher;

    @Column(nullable = false)
    public Integer authorOrder = 1;

    public boolean correspondingAuthor;
}
