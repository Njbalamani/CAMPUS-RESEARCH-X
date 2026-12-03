package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.budgets.Budget;
import com.campusresearchx.crx.budgets.BudgetRepository;
import com.campusresearchx.crx.budgets.BudgetService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.DisbursementStatus;
import com.campusresearchx.crx.common.DomainEnums.ExpenseStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;

@Service
public class FundingService {

    private final BudgetRepository budgetRepository;
    private final BudgetService budgetService;
    private final FundingDisbursementRepository disbursementRepository;
    private final ExpenseRepository expenseRepository;
    private final AuditService auditService;

    public FundingService(BudgetRepository budgetRepository, BudgetService budgetService,
                          FundingDisbursementRepository disbursementRepository, ExpenseRepository expenseRepository,
                          AuditService auditService) {
        this.budgetRepository = budgetRepository;
        this.budgetService = budgetService;
        this.disbursementRepository = disbursementRepository;
        this.expenseRepository = expenseRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<FundingDtos.DisbursementView> disbursements(Long budgetId) {
        return disbursementRepository.findByBudgetIdOrderByCreatedAtDesc(budgetId).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<FundingDtos.ExpenseView> expenses(Long budgetId) {
        return expenseRepository.findByBudgetIdOrderByCreatedAtDesc(budgetId).stream().map(this::view).toList();
    }

    @Transactional
    public FundingDtos.DisbursementView createDisbursement(Long budgetId, FundingDtos.DisbursementRequest request) {
        Budget budget = budgetService.getEntity(budgetId);
        validateBudgetActive(budget);
        String reference = request.reference() == null || request.reference().isBlank() ? nextReference() : request.reference().toUpperCase();
        if (disbursementRepository.existsByReferenceIgnoreCase(reference)) {
            throw new DuplicateResourceException("Disbursement reference already exists");
        }
        BigDecimal futureDisbursements = disbursementRepository.findByBudgetIdOrderByCreatedAtDesc(budgetId).stream()
                .filter(d -> d.status != DisbursementStatus.REJECTED)
                .map(d -> d.amount).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(request.amount());
        if (futureDisbursements.compareTo(budget.totalAmount) > 0) {
            throw new BusinessRuleException("Disbursements exceed the approved budget");
        }
        FundingDisbursement disbursement = new FundingDisbursement();
        disbursement.reference = reference;
        disbursement.budget = budget;
        disbursement.amount = request.amount();
        disbursement.scheduledDate = request.scheduledDate();
        disbursement.remarks = request.remarks();
        disbursement.status = DisbursementStatus.PENDING;
        FundingDisbursement saved = disbursementRepository.save(disbursement);
        auditService.log(AuditAction.CREATE, "FundingDisbursement", saved.id, "Created disbursement " + reference);
        return view(saved);
    }

    @Transactional
    public FundingDtos.DisbursementView decideDisbursement(Long id, FundingDtos.DecisionRequest request) {
        FundingDisbursement disbursement = getDisbursement(id);
        if (disbursement.status != DisbursementStatus.PENDING) {
            throw new BusinessRuleException("Only pending disbursements can be approved or rejected");
        }
        disbursement.status = request.approved() ? DisbursementStatus.APPROVED : DisbursementStatus.REJECTED;
        disbursement.approvedAt = java.time.Instant.now();
        disbursement.approvedBy = budgetService.currentUser();
        if (request.remarks() != null) {
            disbursement.remarks = request.remarks();
        }
        auditService.log(request.approved() ? AuditAction.APPROVE : AuditAction.REJECT, "FundingDisbursement", id,
                "Disbursement " + disbursement.reference + " " + disbursement.status);
        return view(disbursementRepository.save(disbursement));
    }

    @Transactional
    public FundingDtos.DisbursementView markDisbursementPaid(Long id) {
        FundingDisbursement disbursement = getDisbursement(id);
        if (disbursement.status != DisbursementStatus.APPROVED) {
            throw new BusinessRuleException("Only approved disbursements can be marked as paid");
        }
        disbursement.status = DisbursementStatus.PAID;
        disbursement.paidDate = LocalDate.now();
        auditService.log(AuditAction.UPDATE, "FundingDisbursement", id, "Disbursement paid " + disbursement.reference);
        return view(disbursementRepository.save(disbursement));
    }

    @Transactional
    public FundingDtos.ExpenseView createExpense(Long budgetId, FundingDtos.ExpenseRequest request) {
        Budget budget = budgetService.getEntity(budgetId);
        validateBudgetActive(budget);
        FundingDtos.UtilizationView utilization = utilizationFor(budget);
        if (utilization.remainingAmount().compareTo(request.amount()) < 0) {
            throw new BusinessRuleException("Expense exceeds the remaining budget");
        }
        Expense expense = new Expense();
        expense.budget = budget;
        expense.category = request.category();
        expense.description = request.description();
        expense.amount = request.amount();
        expense.expenseDate = request.expenseDate() == null ? LocalDate.now() : request.expenseDate();
        expense.receiptDocumentId = request.receiptDocumentId();
        expense.remarks = request.remarks();
        expense.status = ExpenseStatus.SUBMITTED;
        expense.submittedBy = budgetService.currentUser();
        Expense saved = expenseRepository.save(expense);
        auditService.log(AuditAction.CREATE, "Expense", saved.id, "Registered expense " + request.category());
        return view(saved);
    }

    @Transactional
    public FundingDtos.ExpenseView approveExpense(Long id, FundingDtos.DecisionRequest request) {
        Expense expense = getExpense(id);
        if (expense.status != ExpenseStatus.SUBMITTED) {
            throw new BusinessRuleException("Only submitted expenses can be approved or rejected");
        }
        if (request.approved()) {
            FundingDtos.UtilizationView utilization = utilizationFor(expense.budget);
            if (utilization.remainingAmount().compareTo(expense.amount) < 0) {
                throw new BusinessRuleException("Approving this expense would exceed the budget");
            }
            expense.status = ExpenseStatus.APPROVED;
        } else {
            expense.status = ExpenseStatus.REJECTED;
        }
        expense.approvedAt = java.time.Instant.now();
        expense.approvedBy = budgetService.currentUser();
        if (request.remarks() != null) {
            expense.remarks = request.remarks();
        }
        auditService.log(request.approved() ? AuditAction.APPROVE : AuditAction.REJECT, "Expense", id,
                "Expense " + expense.category + " " + expense.status);
        return view(expenseRepository.save(expense));
    }

    @Transactional
    public FundingDtos.ExpenseView markExpensePaid(Long id) {
        Expense expense = getExpense(id);
        if (expense.status != ExpenseStatus.APPROVED) {
            throw new BusinessRuleException("Only approved expenses can be marked as paid");
        }
        expense.status = ExpenseStatus.PAID;
        auditService.log(AuditAction.UPDATE, "Expense", id, "Expense paid " + expense.category);
        return view(expenseRepository.save(expense));
    }

    @Transactional(readOnly = true)
    public FundingDtos.UtilizationView utilization(Long projectId) {
        Budget budget = budgetRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found for project " + projectId));
        return utilizationFor(budget);
    }

    @Transactional(readOnly = true)
    public List<FundingDtos.UtilizationView> reports() {
        return budgetRepository.findAll().stream().map(this::utilizationFor).toList();
    }

    private FundingDtos.UtilizationView utilizationFor(Budget budget) {
        List<Expense> expenses = expenseRepository.findByBudgetIdOrderByCreatedAtDesc(budget.id);
        BigDecimal approved = sum(expenses.stream().filter(e -> e.status == ExpenseStatus.APPROVED).map(e -> e.amount).toList());
        BigDecimal paid = sum(expenses.stream().filter(e -> e.status == ExpenseStatus.PAID).map(e -> e.amount).toList());
        BigDecimal disbursed = disbursementRepository.findByBudgetIdOrderByCreatedAtDesc(budget.id).stream()
                .filter(d -> d.status == DisbursementStatus.PAID)
                .map(d -> d.amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal utilized = approved.add(paid);
        BigDecimal remaining = budget.totalAmount.subtract(utilized).max(BigDecimal.ZERO);
        BigDecimal percentage = budget.totalAmount.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : utilized.multiply(BigDecimal.valueOf(100)).divide(budget.totalAmount, 2, RoundingMode.HALF_UP);
        return new FundingDtos.UtilizationView(budget.project.id, budget.project.code, budget.project.title,
                budget.totalAmount, budget.allocatedAmount, disbursed, approved, paid, utilized, remaining,
                percentage, budget.status);
    }

    private void validateBudgetActive(Budget budget) {
        if (budget.status != com.campusresearchx.crx.common.DomainEnums.BudgetStatus.ACTIVE) {
            throw new BusinessRuleException("Transactions require an active budget");
        }
    }

    private FundingDisbursement getDisbursement(Long id) {
        return disbursementRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("FundingDisbursement", id));
    }

    private Expense getExpense(Long id) {
        return expenseRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Expense", id));
    }

    private FundingDtos.DisbursementView view(FundingDisbursement disbursement) {
        return new FundingDtos.DisbursementView(disbursement.id, disbursement.reference, disbursement.budget.id,
                disbursement.amount, disbursement.scheduledDate, disbursement.paidDate, disbursement.status,
                disbursement.approvedBy == null ? null : disbursement.approvedBy.email, disbursement.approvedAt, disbursement.remarks);
    }

    private FundingDtos.ExpenseView view(Expense expense) {
        return new FundingDtos.ExpenseView(expense.id, expense.budget.id, expense.category, expense.description,
                expense.amount, expense.expenseDate, expense.receiptDocumentId, expense.status,
                expense.submittedBy == null ? null : expense.submittedBy.email,
                expense.approvedBy == null ? null : expense.approvedBy.email, expense.approvedAt, expense.remarks);
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String nextReference() {
        int year = Year.now().getValue();
        long sequence = disbursementRepository.count() + 1;
        String candidate;
        do {
            candidate = "DIS-" + year + "-" + String.format("%04d", sequence++);
        } while (disbursementRepository.existsByReferenceIgnoreCase(candidate));
        return candidate;
    }
}
