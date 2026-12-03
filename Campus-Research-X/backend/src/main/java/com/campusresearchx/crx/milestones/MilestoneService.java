package com.campusresearchx.crx.milestones;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.Decision;
import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.projects.ProjectMemberRepository;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.researchers.ResearcherRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class MilestoneService {

    private final MilestoneRepository milestoneRepository;
    private final MilestoneReviewRepository reviewRepository;
    private final ResearchProjectRepository projectRepository;
    private final ResearcherRepository researcherRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public MilestoneService(MilestoneRepository milestoneRepository, MilestoneReviewRepository reviewRepository,
                            ResearchProjectRepository projectRepository, ResearcherRepository researcherRepository,
                            ProjectMemberRepository memberRepository, UserRepository userRepository, AuditService auditService) {
        this.milestoneRepository = milestoneRepository;
        this.reviewRepository = reviewRepository;
        this.projectRepository = projectRepository;
        this.researcherRepository = researcherRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<MilestoneDtos.View> search(String search, Long projectId, MilestoneStatus status, Boolean overdue, Pageable pageable) {
        Specification<Milestone> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("description")), value)));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (Boolean.TRUE.equals(overdue)) {
                predicates.add(cb.or(
                        cb.equal(root.get("status"), MilestoneStatus.OVERDUE),
                        cb.and(cb.lessThan(root.get("dueDate"), LocalDate.now()),
                                cb.notEqual(root.get("status"), MilestoneStatus.APPROVED))));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return milestoneRepository.findAll(specification, pageable).map(this::view);
    }

    @Transactional(readOnly = true)
    public MilestoneDtos.View findById(Long id) {
        return view(getEntity(id));
    }

    @Transactional
    public MilestoneDtos.View create(MilestoneDtos.Request request) {
        ResearchProject project = getProject(request.projectId());
        validateProjectEditable(project);
        Milestone milestone = new Milestone();
        apply(milestone, request);
        milestone.status = MilestoneStatus.PENDING;
        Milestone saved = milestoneRepository.save(milestone);
        auditService.log(AuditAction.CREATE, "Milestone", saved.id, "Created milestone " + saved.title);
        return view(saved);
    }

    @Transactional
    public MilestoneDtos.View update(Long id, MilestoneDtos.Request request) {
        Milestone milestone = getEntity(id);
        if (milestone.status == MilestoneStatus.APPROVED) {
            throw new BusinessRuleException("Approved milestones cannot be edited");
        }
        ResearchProject project = getProject(request.projectId());
        validateProjectEditable(project);
        apply(milestone, request);
        if (request.progressPercentage() != null && request.progressPercentage() > 0 && milestone.status == MilestoneStatus.PENDING) {
            milestone.status = MilestoneStatus.IN_PROGRESS;
        }
        auditService.log(AuditAction.UPDATE, "Milestone", id, "Updated milestone " + milestone.title);
        return view(milestoneRepository.save(milestone));
    }

    @Transactional
    public MilestoneDtos.View submit(Long id, MilestoneDtos.SubmitRequest request) {
        Milestone milestone = getEntity(id);
        if (milestone.status == MilestoneStatus.APPROVED || milestone.status == MilestoneStatus.SUBMITTED) {
            throw new BusinessRuleException("This milestone has already been submitted or approved");
        }
        milestone.status = MilestoneStatus.SUBMITTED;
        milestone.progressPercentage = request.progressPercentage() == null ? 100 : request.progressPercentage();
        milestone.evidenceDocumentId = request.evidenceDocumentId();
        milestone.submittedAt = Instant.now();
        auditService.log(AuditAction.SUBMIT, "Milestone", id, "Submitted milestone " + milestone.title);
        return view(milestoneRepository.save(milestone));
    }

    @Transactional
    public MilestoneDtos.View review(Long id, MilestoneDtos.ReviewRequest request) {
        Milestone milestone = getEntity(id);
        if (milestone.status != MilestoneStatus.SUBMITTED) {
            throw new BusinessRuleException("Only submitted milestones can be reviewed");
        }
        MilestoneReview review = new MilestoneReview();
        review.milestone = milestone;
        review.reviewer = currentUser();
        review.decision = request.approved() ? Decision.APPROVED : Decision.REJECTED;
        review.comments = request.comments();
        review.reviewedAt = Instant.now();
        milestone.reviews.add(review);
        milestone.status = request.approved() ? MilestoneStatus.APPROVED : MilestoneStatus.REJECTED;
        if (request.approved()) {
            milestone.progressPercentage = 100;
            milestone.completedAt = Instant.now();
        }
        auditService.log(request.approved() ? AuditAction.APPROVE : AuditAction.REJECT, "Milestone", id,
                (request.approved() ? "Approved" : "Rejected") + " milestone " + milestone.title);
        return view(milestoneRepository.save(milestone));
    }

    @Transactional
    public int markOverdueMilestones() {
        List<Milestone> overdue = milestoneRepository.findByDueDateBeforeAndStatusNotIn(LocalDate.now(),
                List.of(MilestoneStatus.APPROVED, MilestoneStatus.OVERDUE));
        overdue.forEach(milestone -> {
            milestone.status = MilestoneStatus.OVERDUE;
            auditService.log(AuditAction.UPDATE, "Milestone", milestone.id, "Milestone is overdue");
        });
        milestoneRepository.saveAll(overdue);
        return overdue.size();
    }

    @Transactional(readOnly = true)
    public MilestoneDtos.ProgressView progressReport(Long projectId) {
        ResearchProject project = getProject(projectId);
        List<Milestone> milestones = milestoneRepository.findByProjectIdOrderByDueDateAsc(projectId);
        long approved = milestones.stream().filter(m -> m.status == MilestoneStatus.APPROVED).count();
        long pending = milestones.stream().filter(m -> m.status != MilestoneStatus.APPROVED && !isOverdue(m)).count();
        long overdue = milestones.stream().filter(this::isOverdue).count();
        double percentage = milestones.isEmpty() ? 0 : Math.round((approved * 100.0 / milestones.size()) * 100.0) / 100.0;
        return new MilestoneDtos.ProgressView(project.id, project.code, milestones.size(), approved, pending, overdue,
                percentage, milestones.stream().map(this::view).toList());
    }

    @Transactional
    public void delete(Long id) {
        Milestone milestone = getEntity(id);
        if (milestone.status == MilestoneStatus.APPROVED) {
            throw new BusinessRuleException("Approved milestones cannot be deleted");
        }
        milestoneRepository.delete(milestone);
        auditService.log(AuditAction.DELETE, "Milestone", id, "Deleted milestone " + milestone.title);
    }

    public Milestone getEntity(Long id) {
        return milestoneRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Milestone", id));
    }

    private void apply(Milestone milestone, MilestoneDtos.Request request) {
        ResearchProject project = getProject(request.projectId());
        Researcher owner = null;
        if (request.ownerId() != null) {
            owner = researcherRepository.findById(request.ownerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Researcher", request.ownerId()));
            if (!memberRepository.existsByProjectIdAndResearcherId(project.id, owner.id)) {
                throw new BusinessRuleException("Milestone owner must be a member of the project");
            }
        }
        milestone.project = project;
        milestone.title = request.title();
        milestone.description = request.description();
        milestone.owner = owner;
        milestone.dueDate = request.dueDate();
        milestone.progressPercentage = request.progressPercentage() == null ? 0 : request.progressPercentage();
    }

    private ResearchProject getProject(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("ResearchProject", id));
    }

    private void validateProjectEditable(ResearchProject project) {
        if (project.status == ProjectStatus.COMPLETED || project.status == ProjectStatus.REJECTED) {
            throw new BusinessRuleException("Milestones cannot be managed for completed or rejected projects");
        }
    }

    private boolean isOverdue(Milestone milestone) {
        return milestone.status != MilestoneStatus.APPROVED && milestone.dueDate != null && milestone.dueDate.isBefore(LocalDate.now());
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private MilestoneDtos.View view(Milestone milestone) {
        return new MilestoneDtos.View(milestone.id, milestone.project.id, milestone.project.code, milestone.project.title,
                milestone.title, milestone.description, milestone.owner == null ? null : milestone.owner.id,
                milestone.owner == null ? null : milestone.owner.firstName + " " + milestone.owner.lastName,
                milestone.dueDate, milestone.status, milestone.progressPercentage, milestone.evidenceDocumentId,
                milestone.submittedAt, milestone.completedAt, isOverdue(milestone));
    }
}
