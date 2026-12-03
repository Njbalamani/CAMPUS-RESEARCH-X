package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
import com.campusresearchx.crx.common.DomainEnums.OpportunityStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class GrantDtos {

    private GrantDtos() {
    }

    public record OpportunityRequest(String code,
                                     @NotBlank String title,
                                     @NotBlank String fundingOrganization,
                                     String description,
                                     String eligibility,
                                     @DecimalMin("0") BigDecimal totalFundingAvailable,
                                     String currency,
                                     LocalDate openingDate,
                                     @NotNull LocalDate deadline,
                                     OpportunityStatus status,
                                     String websiteUrl,
                                     String contactEmail) {
    }

    public record OpportunitySummary(Long id, String code, String title, String fundingOrganization,
                                     BigDecimal totalFundingAvailable, String currency, LocalDate openingDate,
                                     LocalDate deadline, OpportunityStatus status) {
    }

    public record ApplicationRequest(String code,
                                     @NotNull Long projectId,
                                     Long opportunityId,
                                     @NotBlank String title,
                                     String summary,
                                     @NotNull @DecimalMin("0.01") BigDecimal requestedAmount) {
    }

    public record EvaluateRequest(boolean approved,
                                  Integer score,
                                  String comments,
                                  @DecimalMin("0") BigDecimal approvedAmount) {
    }

    public record HistoryView(Long id, ApplicationStatus fromStatus, ApplicationStatus toStatus, String action,
                              String actorEmail, String comments, Instant occurredAt) {
    }

    public record ApplicationSummary(Long id, String code, String title, ApplicationStatus status,
                                     BigDecimal requestedAmount, BigDecimal approvedAmount, Long projectId,
                                     String projectTitle, Long opportunityId, String fundingOrganization,
                                     Instant submittedAt, Integer evaluationScore) {
    }

    public record ApplicationDetail(Long id, String code, String title, String summary, ApplicationStatus status,
                                    BigDecimal requestedAmount, BigDecimal approvedAmount, Long projectId,
                                    String projectTitle, Long opportunityId, String opportunityTitle,
                                    String fundingOrganization, Instant submittedAt, Instant evaluatedAt,
                                    Integer evaluationScore, String evaluationComments, String evaluatorEmail,
                                    List<HistoryView> history) {
    }

    public record ApplicationExportView(Long id, String code, String title, ApplicationStatus status,
                                        String projectTitle, String opportunityTitle, BigDecimal requestedAmount,
                                        BigDecimal approvedAmount, Instant submittedAt, Instant evaluatedAt) {
    }
}
