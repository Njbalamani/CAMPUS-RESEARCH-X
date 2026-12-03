package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.common.DomainEnums.BudgetStatus;
import com.campusresearchx.crx.common.DomainEnums.DisbursementStatus;
import com.campusresearchx.crx.common.DomainEnums.ExpenseStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class FundingDtos {

    private FundingDtos() {
    }

    public record DisbursementRequest(String reference,
                                      @NotNull @DecimalMin("0.01") BigDecimal amount,
                                      LocalDate scheduledDate,
                                      String remarks) {
    }

    public record ExpenseRequest(@NotBlank String category,
                                 @NotBlank String description,
                                 @NotNull @DecimalMin("0.01") BigDecimal amount,
                                 LocalDate expenseDate,
                                 Long receiptDocumentId,
                                 String remarks) {
    }

    public record DecisionRequest(boolean approved, String remarks) {
    }

    public record DisbursementView(Long id, String reference, Long budgetId, BigDecimal amount, LocalDate scheduledDate,
                                   LocalDate paidDate, DisbursementStatus status, String approvedByEmail,
                                   Instant approvedAt, String remarks) {
    }

    public record ExpenseView(Long id, Long budgetId, String category, String description, BigDecimal amount,
                              LocalDate expenseDate, Long receiptDocumentId, ExpenseStatus status,
                              String submittedByEmail, String approvedByEmail, Instant approvedAt, String remarks) {
    }

    public record UtilizationView(Long projectId, String projectCode, String projectTitle, BigDecimal totalAmount,
                                  BigDecimal allocatedAmount, BigDecimal disbursedAmount, BigDecimal approvedExpenses,
                                  BigDecimal paidExpenses, BigDecimal totalUtilized, BigDecimal remainingAmount,
                                  BigDecimal utilizationPercentage, BudgetStatus status) {
    }
}
