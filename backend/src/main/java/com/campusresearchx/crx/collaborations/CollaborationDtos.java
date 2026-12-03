package com.campusresearchx.crx.collaborations;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public final class CollaborationDtos {

    private CollaborationDtos() {
    }

    public record GroupRequest(@NotBlank String name, String description, Long projectId, boolean active) {
    }

    public record MemberRequest(@NotNull Long researcherId, @NotBlank String role, String responsibility) {
    }

    public record ActivityRequest(@NotBlank String title, String description, LocalDate activityDate) {
    }

    public record MemberView(Long id, Long researcherId, String researcherName, String role, String responsibility,
                             String invitationStatus, LocalDate joinedAt, boolean active) {
    }

    public record ActivityView(Long id, String title, String description, LocalDate activityDate) {
    }

    public record GroupSummary(Long id, String name, String description, Long projectId, String projectTitle,
                               boolean active, int memberCount, int activityCount) {
    }

    public record GroupDetail(Long id, String name, String description, Long projectId, String projectTitle,
                              boolean active, List<MemberView> members, List<ActivityView> activities) {
    }
}
