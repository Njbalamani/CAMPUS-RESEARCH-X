package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.BaseEntity;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "researchers", uniqueConstraints = {
        @UniqueConstraint(columnNames = "employee_id"),
        @UniqueConstraint(columnNames = "email"),
        @UniqueConstraint(columnNames = "user_id")
})
public class Researcher extends BaseEntity {

    @Column(name = "employee_id", nullable = false, length = 40)
    public String employeeId;

    @Column(nullable = false)
    public String firstName;

    @Column(nullable = false)
    public String lastName;

    @Column(nullable = false)
    public String email;

    public String phone;

    @Column(nullable = false)
    public String designation;

    public String specialization;

    @Column(name = "orcid_id", length = 40)
    public String orcidId;

    public String highestQualification;

    public Integer researchExperienceYears;

    @Column(length = 4000)
    public String bio;

    public LocalDate joinedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ResearcherStatus status = ResearcherStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    public Department department;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    public User user;

    @OneToMany(mappedBy = "researcher", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("endYear DESC")
    public List<ResearchQualification> qualifications = new ArrayList<>();

    @OneToMany(mappedBy = "researcher", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDate DESC")
    public List<ResearchExperience> experiences = new ArrayList<>();
}
