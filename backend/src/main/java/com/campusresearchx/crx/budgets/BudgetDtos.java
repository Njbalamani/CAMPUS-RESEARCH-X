package com.campusresearchx.crx.budgets;

import com.campusresearchx.crx.common.DomainEnums.BudgetStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BudgetDtos {

    private BudgetDtos() {
    }

    public record Request(@NotNull Long projectId,
                          @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
                          String currency,
                          String notes) {
    }

    public record AllocationRequest(@NotBlank String category,
                                    String description,
                                    @NotNull @DecimalMin("0.01") BigDecimal amount) {
    }

    public record AllocationView(Long id, String category, String description, BigDecimal amount, Instant allocatedAt) {
    }

    public record Summary(Long id, Long projectId, String projectCode, String projectTitle, BigDecimal totalAmount,
                          BigDecimal allocatedAmount, String currency, BudgetStatus status, Instant approvedAt,
                          int allocationCount) {
    }

    public record Detail(Long id, Long projectId, String projectCode, String projectTitle, BigDecimal totalAmount,
                         BigDecimal allocatedAmount, String currency, BudgetStatus status, String notes,
                         Instant approvedAt, List<AllocationView> allocations) {
    }
}
