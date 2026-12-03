package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.DomainEnums.InnovationStatus;
import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public final class PatentDtos {

    private PatentDtos() {
    }

    public record InnovationRequest(@NotBlank String title,
                                    String description,
                                    String category,
                                    InnovationStatus status,
                                    LocalDate registrationDate,
                                    Long projectId) {
    }

    public record InnovationView(Long id, String title, String description, String category, InnovationStatus status,
                                 LocalDate registrationDate, Long projectId, String projectTitle, int patentCount) {
    }

    public record PatentRequest(@NotNull Long innovationId,
                                @NotBlank String applicationNumber,
                                @NotBlank String title,
                                String abstractText,
                                String jurisdiction,
                                String patentOffice,
                                LocalDate filingDate,
                                LocalDate grantDate,
                                LocalDate expiryDate,
                                PatentStatus status) {
    }

    public record InventorRequest(@NotNull Long researcherId, Integer inventorOrder, String contribution) {
    }

    public record StatusRequest(@NotNull PatentStatus status) {
    }

    public record InventorView(Long id, Long researcherId, String researcherName, Integer inventorOrder, String contribution) {
    }

    public record PatentView(Long id, Long innovationId, String innovationTitle, String applicationNumber, String title,
                             String abstractText, String jurisdiction, String patentOffice, LocalDate filingDate,
                             LocalDate grantDate, LocalDate expiryDate, PatentStatus status, List<InventorView> inventors,
                             boolean expiringSoon) {
    }
}
