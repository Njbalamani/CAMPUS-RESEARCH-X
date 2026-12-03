package com.campusresearchx.crx.budgets;

import com.campusresearchx.crx.common.DomainEnums.BudgetStatus;
import com.campusresearchx.crx.funding.FundingDtos;
import com.campusresearchx.crx.funding.FundingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;
    private final FundingService fundingService;

    public BudgetController(BudgetService budgetService, FundingService fundingService) {
        this.budgetService = budgetService;
        this.fundingService = fundingService;
    }

    @GetMapping
    public Page<BudgetDtos.Summary> search(@RequestParam(required = false) String search,
                                            @RequestParam(required = false) BudgetStatus status,
                                            @RequestParam(required = false) Long projectId,
                                            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return budgetService.search(search, status, projectId, pageable);
    }

    @GetMapping("/project/{projectId}")
    public BudgetDtos.Detail findByProject(@PathVariable Long projectId) {
        return budgetService.findByProjectId(projectId);
    }

    @GetMapping("/{id}")
    public BudgetDtos.Detail findById(@PathVariable Long id) {
        return budgetService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','FINANCE_OFFICER')")
    public BudgetDtos.Detail create(@Valid @RequestBody BudgetDtos.Request request) {
        return budgetService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public BudgetDtos.Detail update(@PathVariable Long id, @Valid @RequestBody BudgetDtos.Request request) {
        return budgetService.update(id, request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public BudgetDtos.Detail approve(@PathVariable Long id) {
        return budgetService.approve(id);
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public void close(@PathVariable Long id) {
        budgetService.close(id);
    }

    @PostMapping("/{id}/allocations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public BudgetDtos.AllocationView addAllocation(@PathVariable Long id, @Valid @RequestBody BudgetDtos.AllocationRequest request) {
        return budgetService.addAllocation(id, request);
    }

    @PostMapping("/{id}/disbursements")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','FINANCE_OFFICER')")
    public FundingDtos.DisbursementView createDisbursement(@PathVariable Long id,
                                                            @Valid @RequestBody FundingDtos.DisbursementRequest request) {
        return fundingService.createDisbursement(id, request);
    }

    @PostMapping("/{id}/expenses")
    public FundingDtos.ExpenseView createExpense(@PathVariable Long id,
                                                  @Valid @RequestBody FundingDtos.ExpenseRequest request) {
        return fundingService.createExpense(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        budgetService.delete(id);
    }
}
