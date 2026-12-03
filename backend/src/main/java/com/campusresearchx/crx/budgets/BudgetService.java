package com.campusresearchx.crx.budgets;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.BudgetStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ResearchProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public BudgetService(BudgetRepository budgetRepository, ResearchProjectRepository projectRepository,
                         UserRepository userRepository, AuditService auditService) {
        this.budgetRepository = budgetRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<BudgetDtos.Summary> search(String search, BudgetStatus status, Long projectId, Pageable pageable) {
        Specification<Budget> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("project").get("title")), value),
                        cb.like(cb.lower(root.get("project").get("code")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return budgetRepository.findAll(specification, pageable).map(this::summary);
    }

    @Transactional(readOnly = true)
    public BudgetDtos.Detail findById(Long id) {
        return detail(getEntity(id));
    }

    @Transactional(readOnly = true)
    public BudgetDtos.Detail findByProjectId(Long projectId) {
        return detail(budgetRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found for project " + projectId)));
    }

    @Transactional
    public BudgetDtos.Detail create(BudgetDtos.Request request) {
        if (budgetRepository.existsByProjectId(request.projectId())) {
            throw new DuplicateResourceException("A budget already exists for this project");
        }
        ResearchProject project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("ResearchProject", request.projectId()));
        if (project.status == com.campusresearchx.crx.common.DomainEnums.ProjectStatus.COMPLETED) {
            throw new BusinessRuleException("A budget cannot be created for a completed project");
        }
        Budget budget = new Budget();
        budget.project = project;
        budget.totalAmount = request.totalAmount();
        budget.currency = request.currency() == null ? "USD" : request.currency();
        budget.notes = request.notes();
        budget.status = BudgetStatus.DRAFT;
        Budget saved = budgetRepository.save(budget);
        auditService.log(AuditAction.CREATE, "Budget", saved.id, "Created budget for project " + project.code);
        return detail(saved);
    }

    @Transactional
    public BudgetDtos.Detail update(Long id, BudgetDtos.Request request) {
        Budget budget = getEntity(id);
        if (budget.status != BudgetStatus.DRAFT && budget.status != BudgetStatus.ALLOCATED) {
            throw new BusinessRuleException("Only draft or allocated budgets can be edited");
        }
        if (budget.allocatedAmount.compareTo(request.totalAmount()) > 0) {
            throw new BusinessRuleException("Total amount cannot be less than already allocated amount");
        }
        budget.totalAmount = request.totalAmount();
        budget.currency = request.currency() == null ? "USD" : request.currency();
        budget.notes = request.notes();
        auditService.log(AuditAction.UPDATE, "Budget", id, "Updated budget for project " + budget.project.code);
        return detail(budgetRepository.save(budget));
    }

    @Transactional
    public BudgetDtos.Detail approve(Long id) {
        Budget budget = getEntity(id);
        if (budget.status != BudgetStatus.DRAFT && budget.status != BudgetStatus.ALLOCATED) {
            throw new BusinessRuleException("Only draft or allocated budgets can be approved");
        }
        budget.status = BudgetStatus.ACTIVE;
        budget.approvedAt = Instant.now();
        budget.approvedBy = currentUser();
        auditService.log(AuditAction.APPROVE, "Budget", id, "Approved budget for project " + budget.project.code);
        return detail(budgetRepository.save(budget));
    }

    @Transactional
    public BudgetDtos.AllocationView addAllocation(Long id, BudgetDtos.AllocationRequest request) {
        Budget budget = getEntity(id);
        if (budget.status == BudgetStatus.CLOSED) {
            throw new BusinessRuleException("Closed budgets cannot be modified");
        }
        BigDecimal newAllocated = budget.allocatedAmount.add(request.amount());
        if (newAllocated.compareTo(budget.totalAmount) > 0) {
            throw new BusinessRuleException("Allocation exceeds the total approved budget");
        }
        BudgetAllocation allocation = new BudgetAllocation();
        allocation.budget = budget;
        allocation.category = request.category();
        allocation.description = request.description();
        allocation.amount = request.amount();
        allocation.allocatedAt = Instant.now();
        allocation.allocatedBy = currentUser();
        budget.allocations.add(allocation);
        budget.allocatedAmount = newAllocated;
        if (budget.status == BudgetStatus.DRAFT) {
            budget.status = BudgetStatus.ALLOCATED;
        }
        budgetRepository.save(budget);
        auditService.log(AuditAction.CREATE, "BudgetAllocation", allocation.id, "Allocated " + request.amount() + " to " + request.category());
        return new BudgetDtos.AllocationView(allocation.id, allocation.category, allocation.description, allocation.amount, allocation.allocatedAt);
    }

    @Transactional
    public void close(Long id) {
        Budget budget = getEntity(id);
        if (budget.status != BudgetStatus.ACTIVE) {
            throw new BusinessRuleException("Only active budgets can be closed");
        }
        budget.status = BudgetStatus.CLOSED;
        budgetRepository.save(budget);
        auditService.log(AuditAction.UPDATE, "Budget", id, "Closed budget for project " + budget.project.code);
    }

    @Transactional
    public void delete(Long id) {
        Budget budget = getEntity(id);
        if (budget.status != BudgetStatus.DRAFT) {
            throw new BusinessRuleException("Only draft budgets can be deleted");
        }
        budgetRepository.delete(budget);
        auditService.log(AuditAction.DELETE, "Budget", id, "Deleted budget for project " + budget.project.code);
    }

    public Budget getEntity(Long id) {
        return budgetRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }

    public User currentUser() {
        return currentUserOrNull();
    }

    private User currentUserOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private BudgetDtos.Summary summary(Budget budget) {
        return new BudgetDtos.Summary(budget.id, budget.project.id, budget.project.code, budget.project.title,
                budget.totalAmount, budget.allocatedAmount, budget.currency, budget.status, budget.approvedAt,
                budget.allocations.size());
    }

    private BudgetDtos.Detail detail(Budget budget) {
        List<BudgetDtos.AllocationView> allocations = budget.allocations.stream()
                .map(a -> new BudgetDtos.AllocationView(a.id, a.category, a.description, a.amount, a.allocatedAt))
                .toList();
        return new BudgetDtos.Detail(budget.id, budget.project.id, budget.project.code, budget.project.title,
                budget.totalAmount, budget.allocatedAmount, budget.currency, budget.status, budget.notes,
                budget.approvedAt, allocations);
    }

    public static BigDecimal sum(java.util.Collection<BigDecimal> values) {
        return values.stream().filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
