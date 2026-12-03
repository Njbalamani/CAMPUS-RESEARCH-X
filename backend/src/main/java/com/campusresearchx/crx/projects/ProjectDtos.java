package com.campusresearchx.crx.projects;

import com.campusresearchx.crx.common.DomainEnums.Decision;
import com.campusresearchx.crx.common.DomainEnums.ProjectCategory;
import com.campusresearchx.crx.common.DomainEnums.ProjectMemberRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record Request(String code,
                          @NotBlank String title,
                          @NotBlank String abstractText,
                          @NotBlank String objectives,
                          @NotNull ProjectCategory category,
                          @NotNull Long principalInvestigatorId,
                          @NotNull Long departmentId,
                          LocalDate startDate,
                          LocalDate endDate) {
    }

    public record MemberRequest(@NotNull Long researcherId,
                                @NotNull ProjectMemberRole role,
                                String responsibility,
                                LocalDate joinedAt) {
    }

    public record DecisionRequest(boolean approved, String comments) {
    }

    public record MemberView(Long id, Long researcherId, String researcherName, ProjectMemberRole role,
                             String responsibility, LocalDate joinedAt, boolean active) {
    }

    public record ApprovalView(Long id, String reviewerEmail, Decision decision, String comments, Instant decidedAt) {
    }

    public record Summary(Long id, String code, String title, ProjectCategory category, ProjectStatus status,
                          Long principalInvestigatorId, String principalInvestigatorName, Long departmentId,
                          String departmentName, LocalDate startDate, LocalDate endDate, Instant approvalDate,
                          long memberCount) {
    }

    public record Detail(Long id, String code, String title, String abstractText, String objectives,
                         ProjectCategory category, ProjectStatus status, Long principalInvestigatorId,
                         String principalInvestigatorName, Long departmentId, String departmentName,
                         LocalDate startDate, LocalDate endDate, Instant approvalDate, Instant completedAt,
                         List<MemberView> members, List<ApprovalView> approvals) {
    }

    public record ParticipationView(Long projectId, String code, String title, ProjectMemberRole role,
                                    ProjectStatus status, LocalDate joinedAt, boolean active) {
    }

    public record ExportView(Long id, String title, ProjectStatus status, ProjectCategory category, String department,
                             String leadResearcher, BigDecimal budget, LocalDate startDate, LocalDate endDate,
                             int progress) {
    }
}
