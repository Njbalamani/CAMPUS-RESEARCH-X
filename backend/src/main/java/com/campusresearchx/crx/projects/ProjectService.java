package com.campusresearchx.crx.projects;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.budgets.BudgetRepository;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.Decision;
import com.campusresearchx.crx.common.DomainEnums.ProjectMemberRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.departments.DepartmentRepository;
import com.campusresearchx.crx.milestones.Milestone;
import com.campusresearchx.crx.milestones.MilestoneRepository;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.researchers.ResearcherRepository;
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
public class ProjectService {

    private final ResearchProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final ProjectApprovalRepository approvalRepository;
    private final ResearcherRepository researcherRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final BudgetRepository budgetRepository;
    private final MilestoneRepository milestoneRepository;
    private final AuditService auditService;

    public ProjectService(ResearchProjectRepository projectRepository, ProjectMemberRepository memberRepository,
                          ProjectApprovalRepository approvalRepository, ResearcherRepository researcherRepository,
                          DepartmentRepository departmentRepository, UserRepository userRepository,
                          BudgetRepository budgetRepository, MilestoneRepository milestoneRepository,
                          AuditService auditService) {
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.approvalRepository = approvalRepository;
        this.researcherRepository = researcherRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.budgetRepository = budgetRepository;
        this.milestoneRepository = milestoneRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<ProjectDtos.Summary> search(String search, ProjectStatus status, com.campusresearchx.crx.common.DomainEnums.ProjectCategory category,
                                            Long departmentId, Long researcherId, Pageable pageable) {
        return projectRepository.findAll(specification(search, status, category, departmentId, researcherId), pageable)
                .map(this::summary);
    }

    @Transactional(readOnly = true)
    public List<ProjectDtos.ExportView> export(String search, ProjectStatus status, com.campusresearchx.crx.common.DomainEnums.ProjectCategory category,
                                               Long departmentId, Long researcherId) {
        return projectRepository.findAll(specification(search, status, category, departmentId, researcherId),
                        Sort.by(Sort.Direction.ASC, "code")).stream()
                .map(this::exportView)
                .toList();
    }

    private Specification<ResearchProject> specification(String search, ProjectStatus status,
                                                         com.campusresearchx.crx.common.DomainEnums.ProjectCategory category,
                                                         Long departmentId, Long researcherId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("code")), value),
                        cb.like(cb.lower(root.get("abstractText")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (researcherId != null) {
                predicates.add(cb.equal(root.get("principalInvestigator").get("id"), researcherId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    @Transactional(readOnly = true)
    public ProjectDtos.Detail findById(Long id) {
        return detail(getEntity(id));
    }

    @Transactional
    public ProjectDtos.Detail create(ProjectDtos.Request request) {
        validateDates(request.startDate(), request.endDate());
        String code = request.code() == null || request.code().isBlank() ? nextCode() : request.code().toUpperCase();
        if (projectRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Project code already exists");
        }
        Researcher pi = getActiveResearcher(request.principalInvestigatorId());
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.departmentId()));
        ResearchProject project = new ResearchProject();
        project.code = code;
        project.title = request.title();
        project.abstractText = request.abstractText();
        project.objectives = request.objectives();
        project.category = request.category();
        project.principalInvestigator = pi;
        project.department = department;
        project.startDate = request.startDate();
        project.endDate = request.endDate();
        project.status = ProjectStatus.DRAFT;
        ProjectMember member = new ProjectMember();
        member.project = project;
        member.researcher = pi;
        member.role = ProjectMemberRole.PRINCIPAL_INVESTIGATOR;
        member.responsibility = "Principal investigator and project lead";
        member.joinedAt = request.startDate() == null ? LocalDate.now() : request.startDate();
        project.members.add(member);
        ResearchProject saved = projectRepository.save(project);
        auditService.log(AuditAction.CREATE, "ResearchProject", saved.id, "Created project " + saved.code);
        return detail(saved);
    }

    @Transactional
    public ProjectDtos.Detail update(Long id, ProjectDtos.Request request) {
        ResearchProject project = getEntity(id);
        if (project.status == ProjectStatus.COMPLETED || project.status == ProjectStatus.APPROVED || project.status == ProjectStatus.ACTIVE) {
            throw new BusinessRuleException("Approved or completed projects cannot be edited");
        }
        validateDates(request.startDate(), request.endDate());
        Researcher pi = getActiveResearcher(request.principalInvestigatorId());
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.departmentId()));
        project.title = request.title();
        project.abstractText = request.abstractText();
        project.objectives = request.objectives();
        project.category = request.category();
        project.principalInvestigator = pi;
        project.department = department;
        project.startDate = request.startDate();
        project.endDate = request.endDate();
        if (!memberRepository.existsByProjectIdAndResearcherId(project.id, pi.id)) {
            ProjectMember member = new ProjectMember();
            member.project = project;
            member.researcher = pi;
            member.role = ProjectMemberRole.PRINCIPAL_INVESTIGATOR;
            member.responsibility = "Principal investigator and project lead";
            member.joinedAt = LocalDate.now();
            project.members.add(member);
        }
        auditService.log(AuditAction.UPDATE, "ResearchProject", id, "Updated project " + project.code);
        return detail(projectRepository.save(project));
    }

    @Transactional
    public ProjectDtos.Detail submit(Long id) {
        ResearchProject project = getEntity(id);
        if (project.status != ProjectStatus.DRAFT && project.status != ProjectStatus.REJECTED) {
            throw new BusinessRuleException("Only draft or rejected projects can be submitted");
        }
        if (project.members.isEmpty()) {
            throw new BusinessRuleException("A project must have at least one member");
        }
        project.status = ProjectStatus.SUBMITTED;
        auditService.log(AuditAction.SUBMIT, "ResearchProject", id, "Submitted project for approval");
        return detail(projectRepository.save(project));
    }

    @Transactional
    public ProjectDtos.Detail decide(Long id, boolean approved, String comments) {
        ResearchProject project = getEntity(id);
        if (project.status != ProjectStatus.SUBMITTED && project.status != ProjectStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("Only submitted projects can be approved or rejected");
        }
        User reviewer = currentUser();
        ProjectApproval approval = new ProjectApproval();
        approval.project = project;
        approval.reviewer = reviewer;
        approval.decision = approved ? Decision.APPROVED : Decision.REJECTED;
        approval.comments = comments;
        approval.decidedAt = Instant.now();
        project.approvals.add(approval);
        project.status = approved ? ProjectStatus.APPROVED : ProjectStatus.REJECTED;
        if (approved) {
            project.approvalDate = Instant.now();
        }
        auditService.log(approved ? AuditAction.APPROVE : AuditAction.REJECT, "ResearchProject", id,
                (approved ? "Approved" : "Rejected") + " project " + project.code);
        return detail(projectRepository.save(project));
    }

    @Transactional
    public ProjectDtos.Detail complete(Long id) {
        ResearchProject project = getEntity(id);
        if (project.status != ProjectStatus.APPROVED && project.status != ProjectStatus.ACTIVE) {
            throw new BusinessRuleException("Only approved or active projects can be completed");
        }
        project.status = ProjectStatus.COMPLETED;
        project.completedAt = Instant.now();
        auditService.log(AuditAction.APPROVE, "ResearchProject", id, "Completed project " + project.code);
        return detail(projectRepository.save(project));
    }

    @Transactional
    public ProjectDtos.MemberView addMember(Long id, ProjectDtos.MemberRequest request) {
        ResearchProject project = getEntity(id);
        if (project.status == ProjectStatus.COMPLETED || project.status == ProjectStatus.REJECTED) {
            throw new BusinessRuleException("Members cannot be added to completed or rejected projects");
        }
        if (memberRepository.existsByProjectIdAndResearcherId(id, request.researcherId())) {
            throw new DuplicateResourceException("Researcher is already a project member");
        }
        Researcher researcher = getActiveResearcher(request.researcherId());
        ProjectMember member = new ProjectMember();
        member.project = project;
        member.researcher = researcher;
        member.role = request.role();
        member.responsibility = request.responsibility();
        member.joinedAt = request.joinedAt() == null ? LocalDate.now() : request.joinedAt();
        member.active = true;
        memberRepository.save(member);
        auditService.log(AuditAction.ASSIGN, "ProjectMember", member.id, "Added researcher " + researcher.employeeId + " to " + project.code);
        return memberView(member);
    }

    @Transactional
    public void removeMember(Long projectId, Long memberId) {
        ProjectMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("ProjectMember", memberId));
        if (!member.project.id.equals(projectId)) {
            throw new BusinessRuleException("Member does not belong to this project");
        }
        if (member.role == ProjectMemberRole.PRINCIPAL_INVESTIGATOR) {
            throw new BusinessRuleException("The principal investigator cannot be removed from the project");
        }
        memberRepository.delete(member);
        auditService.log(AuditAction.DELETE, "ProjectMember", memberId, "Removed project member");
    }

    @Transactional
    public void delete(Long id) {
        ResearchProject project = getEntity(id);
        if (project.status != ProjectStatus.DRAFT && project.status != ProjectStatus.REJECTED) {
            throw new BusinessRuleException("Only draft or rejected projects can be deleted");
        }
        projectRepository.delete(project);
        auditService.log(AuditAction.DELETE, "ResearchProject", id, "Deleted project " + project.code);
    }

    @Transactional(readOnly = true)
    public Page<ProjectDtos.ParticipationView> participationHistory(Long researcherId, Pageable pageable) {
        return memberRepository.findByResearcherId(researcherId, pageable).map(member -> new ProjectDtos.ParticipationView(
                member.project.id, member.project.code, member.project.title, member.role, member.project.status,
                member.joinedAt, member.active));
    }

    public ResearchProject getEntity(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("ResearchProject", id));
    }

    private ProjectDtos.Summary summary(ResearchProject project) {
        return new ProjectDtos.Summary(project.id, project.code, project.title, project.category, project.status,
                project.principalInvestigator.id, project.principalInvestigator.firstName + " " + project.principalInvestigator.lastName,
                project.department.id, project.department.name, project.startDate, project.endDate, project.approvalDate,
                memberRepository.countByProjectId(project.id));
    }

    private ProjectDtos.ExportView exportView(ResearchProject project) {
        BigDecimal budget = budgetRepository.findByProjectId(project.id).map(b -> b.totalAmount).orElse(null);
        return new ProjectDtos.ExportView(project.id, project.title, project.status, project.category,
                project.department.name,
                project.principalInvestigator.firstName + " " + project.principalInvestigator.lastName,
                budget, project.startDate, project.endDate, progress(project));
    }

    private int progress(ResearchProject project) {
        if (project.status == ProjectStatus.COMPLETED) {
            return 100;
        }
        List<Milestone> milestones = milestoneRepository.findByProjectIdOrderByDueDateAsc(project.id);
        if (milestones.isEmpty()) {
            return project.status == ProjectStatus.ACTIVE ? 50 : 0;
        }
        double average = milestones.stream()
                .mapToInt(milestone -> milestone.progressPercentage == null ? 0 : milestone.progressPercentage)
                .average()
                .orElse(0);
        return (int) Math.round(average);
    }

    private ProjectDtos.Detail detail(ResearchProject project) {
        List<ProjectDtos.MemberView> members = memberRepository.findByProjectId(project.id).stream().map(this::memberView).toList();
        List<ProjectDtos.ApprovalView> approvals = approvalRepository.findByProjectIdOrderByDecidedAtDesc(project.id).stream()
                .map(a -> new ProjectDtos.ApprovalView(a.id, a.reviewer.email, a.decision, a.comments, a.decidedAt)).toList();
        return new ProjectDtos.Detail(project.id, project.code, project.title, project.abstractText, project.objectives,
                project.category, project.status, project.principalInvestigator.id,
                project.principalInvestigator.firstName + " " + project.principalInvestigator.lastName,
                project.department.id, project.department.name, project.startDate, project.endDate, project.approvalDate,
                project.completedAt, members, approvals);
    }

    private ProjectDtos.MemberView memberView(ProjectMember member) {
        return new ProjectDtos.MemberView(member.id, member.researcher.id,
                member.researcher.firstName + " " + member.researcher.lastName, member.role, member.responsibility,
                member.joinedAt, member.active);
    }

    private Researcher getActiveResearcher(Long id) {
        Researcher researcher = researcherRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Researcher", id));
        if (researcher.status != ResearcherStatus.ACTIVE) {
            throw new BusinessRuleException("Only active researchers can be assigned to a project");
        }
        return researcher;
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessRuleException("Project end date cannot be before start date");
        }
    }

    private String nextCode() {
        int year = Year.now().getValue();
        long sequence = projectRepository.count() + 1;
        String candidate;
        do {
            candidate = "PRJ-" + year + "-" + String.format("%04d", sequence++);
        } while (projectRepository.existsByCodeIgnoreCase(candidate));
        return candidate;
    }
}
