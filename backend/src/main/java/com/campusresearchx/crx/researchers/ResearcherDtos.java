package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class ResearcherDtos {

    private ResearcherDtos() {
    }

    public record Request(Long userId,
                          @NotNull Long departmentId,
                          @NotBlank @Size(max = 40) String employeeId,
                          @NotBlank String firstName,
                          @NotBlank String lastName,
                          @NotBlank @Email String email,
                          String phone,
                          @NotBlank String designation,
                          String specialization,
                          String orcidId,
                          String highestQualification,
                          Integer researchExperienceYears,
                          String bio,
                          LocalDate joinedDate,
                          ResearcherStatus status) {
    }

    public record QualificationRequest(@NotBlank String degree, @NotBlank String institution, String fieldOfStudy,
                                       Integer startYear, Integer endYear, String grade) {
    }

    public record ExperienceRequest(@NotBlank String employer, @NotBlank String position, LocalDate startDate,
                                    LocalDate endDate, String description) {
    }

    public record QualificationView(Long id, String degree, String institution, String fieldOfStudy, Integer startYear, Integer endYear, String grade) {
    }

    public record ExperienceView(Long id, String employer, String position, LocalDate startDate, LocalDate endDate, String description) {
    }

    public record Summary(Long id, String employeeId, String firstName, String lastName, String fullName, String email,
                          String phone, Long departmentId, String departmentName, String designation, String specialization,
                          String orcidId, String highestQualification, Integer researchExperienceYears, ResearcherStatus status,
                          Long userId, LocalDate joinedDate) {
    }

    public record Detail(Long id, String employeeId, String firstName, String lastName, String fullName, String email,
                         String phone, Long departmentId, String departmentName, String designation, String specialization,
                         String orcidId, String highestQualification, Integer researchExperienceYears, String bio,
                         ResearcherStatus status, Long userId, LocalDate joinedDate,
                         List<QualificationView> qualifications, List<ExperienceView> experiences) {
    }

    public static Summary summary(Researcher researcher) {
        return new Summary(researcher.id, researcher.employeeId, researcher.firstName, researcher.lastName,
                researcher.firstName + " " + researcher.lastName, researcher.email, researcher.phone,
                researcher.department.id, researcher.department.name, researcher.designation, researcher.specialization,
                researcher.orcidId, researcher.highestQualification, researcher.researchExperienceYears, researcher.status,
                researcher.user == null ? null : researcher.user.id, researcher.joinedDate);
    }

    public static Detail detail(Researcher researcher) {
        List<QualificationView> qualifications = researcher.qualifications.stream()
                .map(q -> new QualificationView(q.id, q.degree, q.institution, q.fieldOfStudy, q.startYear, q.endYear, q.grade))
                .toList();
        List<ExperienceView> experiences = researcher.experiences.stream()
                .map(e -> new ExperienceView(e.id, e.employer, e.position, e.startDate, e.endDate, e.description))
                .toList();
        return new Detail(researcher.id, researcher.employeeId, researcher.firstName, researcher.lastName,
                researcher.firstName + " " + researcher.lastName, researcher.email, researcher.phone,
                researcher.department.id, researcher.department.name, researcher.designation, researcher.specialization,
                researcher.orcidId, researcher.highestQualification, researcher.researchExperienceYears, researcher.bio,
                researcher.status, researcher.user == null ? null : researcher.user.id, researcher.joinedDate,
                qualifications, experiences);
    }
}
