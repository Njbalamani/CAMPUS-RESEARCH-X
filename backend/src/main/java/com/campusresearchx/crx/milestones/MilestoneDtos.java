package com.campusresearchx.crx.milestones;

import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class MilestoneDtos {

    private MilestoneDtos() {
    }

    public record Request(@NotNull Long projectId,
                          @NotBlank String title,
                          String description,
                          Long ownerId,
                          LocalDate dueDate,
                          @Min(0) @Max(100) Integer progressPercentage) {
    }

    public record SubmitRequest(@Min(0) @Max(100) Integer progressPercentage, Long evidenceDocumentId) {
    }

    public record ReviewRequest(boolean approved, String comments) {
    }

    public record View(Long id, Long projectId, String projectCode, String projectTitle, String title, String description,
                       Long ownerId, String ownerName, LocalDate dueDate, MilestoneStatus status,
                       Integer progressPercentage, Long evidenceDocumentId, Instant submittedAt, Instant completedAt,
                       boolean overdue) {
    }

    public record ProgressView(Long projectId, String projectCode, long totalMilestones, long approvedMilestones,
                               long pendingMilestones, long overdueMilestones, double completionPercentage,
                               List<View> milestones) {
    }
}
