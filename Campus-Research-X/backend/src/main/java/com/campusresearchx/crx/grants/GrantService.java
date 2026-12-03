package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.OpportunityStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Service
public class GrantService {

    private final GrantOpportunityRepository opportunityRepository;
    private final GrantApplicationRepository applicationRepository;
    private final GrantApplicationHistoryRepository historyRepository;
    private final ResearchProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public GrantService(GrantOpportunityRepository opportunityRepository, GrantApplicationRepository applicationRepository,
                        GrantApplicationHistoryRepository historyRepository, ResearchProjectRepository projectRepository,
                        UserRepository userRepository, AuditService auditService) {
        this.opportunityRepository = opportunityRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<GrantDtos.OpportunitySummary> searchOpportunities(String search, OpportunityStatus status, Pageable pageable) {
        Specification<GrantOpportunity> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("fundingOrganization")), value),
                        cb.like(cb.lower(root.get("code")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return opportunityRepository.findAll(specification, pageable).map(this::opportunitySummary);
    }

    @Transactional(readOnly = true)
    public GrantDtos.OpportunitySummary findOpportunity(Long id) {
        return opportunitySummary(getOpportunity(id));
    }

    @Transactional
    public GrantDtos.OpportunitySummary createOpportunity(GrantDtos.OpportunityRequest request) {
        String code = request.code() == null || request.code().isBlank() ? nextOpportunityCode() : request.code().toUpperCase();
        if (opportunityRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Grant opportunity code already exists");
        }
        GrantOpportunity opportunity = new GrantOpportunity();
        apply(opportunity, request);
        opportunity.code = code;
        GrantOpportunity saved = opportunityRepository.save(opportunity);
        auditService.log(AuditAction.CREATE, "GrantOpportunity", saved.id, "Created opportunity " + saved.code);
        return opportunitySummary(saved);
    }

    @Transactional
    public GrantDtos.OpportunitySummary updateOpportunity(Long id, GrantDtos.OpportunityRequest request) {
        GrantOpportunity opportunity = getOpportunity(id);
        apply(opportunity, request);
        auditService.log(AuditAction.UPDATE, "GrantOpportunity", id, "Updated opportunity " + opportunity.code);
        return opportunitySummary(opportunityRepository.save(opportunity));
    }

    @Transactional
    public void deleteOpportunity(Long id) {
        GrantOpportunity opportunity = getOpportunity(id);
        boolean used = applicationRepository.findAll((root, query, cb) -> cb.equal(root.get("opportunity").get("id"), id)).size() > 0;
        if (used) {
            throw new BusinessRuleException("Opportunity cannot be deleted because applications reference it");
        }
        opportunityRepository.delete(opportunity);
        auditService.log(AuditAction.DELETE, "GrantOpportunity", id, "Deleted opportunity " + opportunity.code);
    }

    @Transactional(readOnly = true)
    public Page<GrantDtos.ApplicationSummary> searchApplications(String search, ApplicationStatus status, Long projectId,
                                                                  Long opportunityId, Pageable pageable) {
        Specification<GrantApplication> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("code")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            if (opportunityId != null) {
                predicates.add(cb.equal(root.get("opportunity").get("id"), opportunityId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return applicationRepository.findAll(specification, pageable).map(this::applicationSummary);
    }

    @Transactional(readOnly = true)
    public GrantDtos.ApplicationDetail findApplication(Long id) {
        return applicationDetail(getApplication(id));
    }

    @Transactional(readOnly = true)
    public List<GrantDtos.ApplicationExportView> exportApplications() {
        return applicationRepository.findAll(Sort.by(Sort.Direction.ASC, "code")).stream()
                .map(this::applicationExportView)
                .toList();
    }

    @Transactional
    public GrantDtos.ApplicationDetail createApplication(GrantDtos.ApplicationRequest request) {
        ResearchProject project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("ResearchProject", request.projectId()));
        GrantOpportunity opportunity = null;
        if (request.opportunityId() != null) {
            opportunity = getOpportunity(request.opportunityId());
            if (opportunity.status != OpportunityStatus.OPEN || opportunity.deadline.isBefore(LocalDate.now())) {
                throw new BusinessRuleException("Grant opportunity is not open for applications");
            }
            if (applicationRepository.existsByProjectIdAndOpportunityId(project.id, opportunity.id)) {
                throw new DuplicateResourceException("An application already exists for this project and opportunity");
            }
        }
        String code = request.code() == null || request.code().isBlank() ? nextApplicationCode() : request.code().toUpperCase();
        if (applicationRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Grant application code already exists");
        }
        GrantApplication application = new GrantApplication();
        application.code = code;
        application.title = request.title();
        application.summary = request.summary();
        application.requestedAmount = request.requestedAmount();
        application.project = project;
        application.opportunity = opportunity;
        application.status = ApplicationStatus.DRAFT;
        addHistory(application, null, ApplicationStatus.DRAFT, "CREATED", "Grant application created");
        GrantApplication saved = applicationRepository.save(application);
        auditService.log(AuditAction.CREATE, "GrantApplication", saved.id, "Created application " + saved.code);
        return applicationDetail(saved);
    }

    @Transactional
    public GrantDtos.ApplicationDetail updateApplication(Long id, GrantDtos.ApplicationRequest request) {
        GrantApplication application = getApplication(id);
        if (application.status != ApplicationStatus.DRAFT && application.status != ApplicationStatus.REJECTED) {
            throw new BusinessRuleException("Only draft or rejected applications can be edited");
        }
        ResearchProject project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("ResearchProject", request.projectId()));
        GrantOpportunity opportunity = request.opportunityId() == null ? null : getOpportunity(request.opportunityId());
        application.title = request.title();
        application.summary = request.summary();
        application.requestedAmount = request.requestedAmount();
        application.project = project;
        application.opportunity = opportunity;
        auditService.log(AuditAction.UPDATE, "GrantApplication", id, "Updated application " + application.code);
        return applicationDetail(applicationRepository.save(application));
    }

    @Transactional
    public GrantDtos.ApplicationDetail submitApplication(Long id) {
        GrantApplication application = getApplication(id);
        if (application.status != ApplicationStatus.DRAFT && application.status != ApplicationStatus.REJECTED) {
            throw new BusinessRuleException("Only draft or rejected applications can be submitted");
        }
        if (application.opportunity != null) {
            if (application.opportunity.status != OpportunityStatus.OPEN) {
                throw new BusinessRuleException("The grant opportunity is closed");
            }
            if (application.opportunity.deadline != null && application.opportunity.deadline.isBefore(LocalDate.now())) {
                throw new BusinessRuleException("The grant application deadline has passed");
            }
        }
        ApplicationStatus previous = application.status;
        application.status = ApplicationStatus.SUBMITTED;
        application.submittedAt = Instant.now();
        addHistory(application, previous, ApplicationStatus.SUBMITTED, "SUBMITTED", "Application submitted for review");
        auditService.log(AuditAction.SUBMIT, "GrantApplication", id, "Submitted application " + application.code);
        return applicationDetail(applicationRepository.save(application));
    }

    @Transactional
    public GrantDtos.ApplicationDetail evaluateApplication(Long id, GrantDtos.EvaluateRequest request) {
        GrantApplication application = getApplication(id);
        if (application.status != ApplicationStatus.SUBMITTED && application.status != ApplicationStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("Only submitted applications can be evaluated");
        }
        if (request.score() != null && (request.score() < 0 || request.score() > 100)) {
            throw new BusinessRuleException("Evaluation score must be between 0 and 100");
        }
        ApplicationStatus previous = application.status;
        application.status = request.approved() ? ApplicationStatus.APPROVED : ApplicationStatus.REJECTED;
        application.evaluationScore = request.score();
        application.evaluationComments = request.comments();
        application.evaluatedAt = Instant.now();
        application.evaluatedBy = currentUser();
        if (request.approved()) {
            BigDecimal amount = request.approvedAmount() == null ? application.requestedAmount : request.approvedAmount();
            if (amount.compareTo(application.requestedAmount) > 0) {
                throw new BusinessRuleException("Approved amount cannot exceed requested amount");
            }
            application.approvedAmount = amount;
        } else {
            application.approvedAmount = BigDecimal.ZERO;
        }
        addHistory(application, previous, application.status, request.approved() ? "APPROVED" : "REJECTED", request.comments());
        auditService.log(request.approved() ? AuditAction.APPROVE : AuditAction.REJECT, "GrantApplication", id,
                (request.approved() ? "Approved" : "Rejected") + " application " + application.code);
        return applicationDetail(applicationRepository.save(application));
    }

    @Transactional
    public void deleteApplication(Long id) {
        GrantApplication application = getApplication(id);
        if (application.status != ApplicationStatus.DRAFT) {
            throw new BusinessRuleException("Only draft applications can be deleted");
        }
        applicationRepository.delete(application);
        auditService.log(AuditAction.DELETE, "GrantApplication", id, "Deleted application " + application.code);
    }

    public GrantOpportunity getOpportunity(Long id) {
        return opportunityRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("GrantOpportunity", id));
    }

    public GrantApplication getApplication(Long id) {
        return applicationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("GrantApplication", id));
    }

    private void apply(GrantOpportunity opportunity, GrantDtos.OpportunityRequest request) {
        opportunity.title = request.title();
        opportunity.fundingOrganization = request.fundingOrganization();
        opportunity.description = request.description();
        opportunity.eligibility = request.eligibility();
        opportunity.totalFundingAvailable = request.totalFundingAvailable();
        opportunity.currency = request.currency() == null ? "USD" : request.currency();
        opportunity.openingDate = request.openingDate();
        opportunity.deadline = request.deadline();
        opportunity.status = request.status() == null ? OpportunityStatus.OPEN : request.status();
        opportunity.websiteUrl = request.websiteUrl();
        opportunity.contactEmail = request.contactEmail();
    }

    private void addHistory(GrantApplication application, ApplicationStatus from, ApplicationStatus to, String action, String comments) {
        GrantApplicationHistory history = new GrantApplicationHistory();
        history.application = application;
        history.fromStatus = from;
        history.toStatus = to;
        history.action = action;
        history.comments = comments;
        history.actor = currentUserOrNull();
        history.occurredAt = Instant.now();
        application.history.add(history);
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private User currentUserOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private GrantDtos.OpportunitySummary opportunitySummary(GrantOpportunity opportunity) {
        return new GrantDtos.OpportunitySummary(opportunity.id, opportunity.code, opportunity.title,
                opportunity.fundingOrganization, opportunity.totalFundingAvailable, opportunity.currency,
                opportunity.openingDate, opportunity.deadline, opportunity.status);
    }

    private GrantDtos.ApplicationSummary applicationSummary(GrantApplication application) {
        return new GrantDtos.ApplicationSummary(application.id, application.code, application.title, application.status,
                application.requestedAmount, application.approvedAmount, application.project.id, application.project.title,
                application.opportunity == null ? null : application.opportunity.id,
                application.opportunity == null ? null : application.opportunity.fundingOrganization,
                application.submittedAt, application.evaluationScore);
    }

    private GrantDtos.ApplicationExportView applicationExportView(GrantApplication application) {
        return new GrantDtos.ApplicationExportView(application.id, application.code, application.title, application.status,
                application.project.title,
                application.opportunity == null ? "" : application.opportunity.title,
                application.requestedAmount, application.approvedAmount,
                application.submittedAt, application.evaluatedAt);
    }

    private GrantDtos.ApplicationDetail applicationDetail(GrantApplication application) {
        List<GrantDtos.HistoryView> history = application.history.stream()
                .sorted((a, b) -> b.occurredAt.compareTo(a.occurredAt))
                .map(h -> new GrantDtos.HistoryView(h.id, h.fromStatus, h.toStatus, h.action,
                        h.actor == null ? "system" : h.actor.email, h.comments, h.occurredAt))
                .toList();
        return new GrantDtos.ApplicationDetail(application.id, application.code, application.title, application.summary,
                application.status, application.requestedAmount, application.approvedAmount, application.project.id,
                application.project.title, application.opportunity == null ? null : application.opportunity.id,
                application.opportunity == null ? null : application.opportunity.title,
                application.opportunity == null ? null : application.opportunity.fundingOrganization,
                application.submittedAt, application.evaluatedAt, application.evaluationScore,
                application.evaluationComments, application.evaluatedBy == null ? null : application.evaluatedBy.email, history);
    }

    private String nextOpportunityCode() {
        int year = Year.now().getValue();
        long sequence = opportunityRepository.count() + 1;
        String candidate;
        do {
            candidate = "OPP-" + year + "-" + String.format("%04d", sequence++);
        } while (opportunityRepository.existsByCodeIgnoreCase(candidate));
        return candidate;
    }

    private String nextApplicationCode() {
        int year = Year.now().getValue();
        long sequence = applicationRepository.count() + 1;
        String candidate;
        do {
            candidate = "GRA-" + year + "-" + String.format("%04d", sequence++);
        } while (applicationRepository.existsByCodeIgnoreCase(candidate));
        return candidate;
    }
}
