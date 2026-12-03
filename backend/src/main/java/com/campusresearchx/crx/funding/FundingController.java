package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.common.CsvWriter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/funding")
@Tag(name = "Funding", description = "Budget utilization, disbursements and expense reporting")
public class FundingController {

    private static final List<String> EXPORT_HEADER = List.of(
            "project title", "allocated amount", "disbursed amount", "expense amount",
            "remaining amount", "utilization percentage");

    private final FundingService fundingService;

    public FundingController(FundingService fundingService) {
        this.fundingService = fundingService;
    }

    @GetMapping("/budgets/{budgetId}/disbursements")
    public List<FundingDtos.DisbursementView> disbursements(@PathVariable Long budgetId) {
        return fundingService.disbursements(budgetId);
    }

    @PostMapping("/budgets/{budgetId}/disbursements")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public FundingDtos.DisbursementView createDisbursement(@PathVariable Long budgetId,
                                                            @Valid @RequestBody FundingDtos.DisbursementRequest request) {
        return fundingService.createDisbursement(budgetId, request);
    }

    @GetMapping("/budgets/{budgetId}/expenses")
    public List<FundingDtos.ExpenseView> expenses(@PathVariable Long budgetId) {
        return fundingService.expenses(budgetId);
    }

    @PostMapping("/budgets/{budgetId}/expenses")
    public FundingDtos.ExpenseView createExpense(@PathVariable Long budgetId,
                                                  @Valid @RequestBody FundingDtos.ExpenseRequest request) {
        return fundingService.createExpense(budgetId, request);
    }

    @PostMapping("/disbursements/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public FundingDtos.DisbursementView approveDisbursement(@PathVariable Long id,
                                                             @Valid @RequestBody FundingDtos.DecisionRequest request) {
        return fundingService.decideDisbursement(id, request);
    }

    @PostMapping("/disbursements/{id}/pay")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_OFFICER')")
    public FundingDtos.DisbursementView payDisbursement(@PathVariable Long id) {
        return fundingService.markDisbursementPaid(id);
    }

    @PostMapping("/expenses/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public FundingDtos.ExpenseView approveExpense(@PathVariable Long id,
                                                   @Valid @RequestBody FundingDtos.DecisionRequest request) {
        return fundingService.approveExpense(id, request);
    }

    @PostMapping("/expenses/{id}/pay")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_OFFICER')")
    public FundingDtos.ExpenseView payExpense(@PathVariable Long id) {
        return fundingService.markExpensePaid(id);
    }

    @GetMapping("/utilization/{projectId}")
    public FundingDtos.UtilizationView utilization(@PathVariable Long projectId) {
        return fundingService.utilization(projectId);
    }

    @GetMapping("/reports")
    public List<FundingDtos.UtilizationView> reports() {
        return fundingService.reports();
    }

    @GetMapping("/export")
    @Operation(summary = "Export funding utilization as CSV")
    public ResponseEntity<byte[]> export() {
        List<List<String>> rows = fundingService.reports().stream()
                .map(report -> Arrays.asList(
                        report.projectTitle(),
                        report.allocatedAmount() == null ? "" : report.allocatedAmount().toPlainString(),
                        report.disbursedAmount() == null ? "" : report.disbursedAmount().toPlainString(),
                        report.totalUtilized() == null ? "" : report.totalUtilized().toPlainString(),
                        report.remainingAmount() == null ? "" : report.remainingAmount().toPlainString(),
                        report.utilizationPercentage() == null ? "" : report.utilizationPercentage().toPlainString()))
                .toList();
        return CsvWriter.response("funding-utilization.csv", CsvWriter.write(EXPORT_HEADER, rows));
    }
}
