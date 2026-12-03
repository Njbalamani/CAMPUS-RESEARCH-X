package com.campusresearchx.crx.collaborations;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class CollaborationService {

    private final CollaborationGroupRepository groupRepository;
    private final CollaborationMemberRepository memberRepository;
    private final CollaborationActivityRepository activityRepository;
    private final ResearchProjectRepository projectRepository;
    private final ResearcherRepository researcherRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public CollaborationService(CollaborationGroupRepository groupRepository, CollaborationMemberRepository memberRepository,
                                 CollaborationActivityRepository activityRepository, ResearchProjectRepository projectRepository,
                                 ResearcherRepository researcherRepository, UserRepository userRepository, AuditService auditService) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.activityRepository = activityRepository;
        this.projectRepository = projectRepository;
        this.researcherRepository = researcherRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<CollaborationDtos.GroupSummary> search(String search, Long projectId, Boolean active, Pageable pageable) {
        Specification<CollaborationGroup> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%"));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return groupRepository.findAll(specification, pageable).map(this::summary);
    }

    @Transactional(readOnly = true)
    public CollaborationDtos.GroupDetail findById(Long id) {
        return detail(getGroup(id));
    }

    @Transactional
    public CollaborationDtos.GroupDetail create(CollaborationDtos.GroupRequest request) {
        CollaborationGroup group = new CollaborationGroup();
        apply(group, request);
        group.createdBy = currentUserOrNull();
        CollaborationGroup saved = groupRepository.save(group);
        auditService.log(AuditAction.CREATE, "CollaborationGroup", saved.id, "Created collaboration group " + saved.name);
        return detail(saved);
    }

    @Transactional
    public CollaborationDtos.GroupDetail update(Long id, CollaborationDtos.GroupRequest request) {
        CollaborationGroup group = getGroup(id);
        apply(group, request);
        auditService.log(AuditAction.UPDATE, "CollaborationGroup", id, "Updated collaboration group " + group.name);
        return detail(groupRepository.save(group));
    }

    @Transactional
    public CollaborationDtos.MemberView inviteMember(Long id, CollaborationDtos.MemberRequest request) {
        CollaborationGroup group = getGroup(id);
        if (memberRepository.existsByGroupIdAndResearcherId(id, request.researcherId())) {
            throw new DuplicateResourceException("Researcher is already a collaboration member");
        }
        Researcher researcher = researcherRepository.findById(request.researcherId())
                .orElseThrow(() -> new ResourceNotFoundException("Researcher", request.researcherId()));
        if (researcher.status != ResearcherStatus.ACTIVE) {
            throw new BusinessRuleException("Only active researchers can be invited");
        }
        CollaborationMember member = new CollaborationMember();
        member.group = group;
        member.researcher = researcher;
        member.role = request.role();
        member.responsibility = request.responsibility();
        member.invitationStatus = "INVITED";
        member.joinedAt = LocalDate.now();
        member.active = true;
        CollaborationMember saved = memberRepository.save(member);
        auditService.log(AuditAction.ASSIGN, "CollaborationMember", saved.id, "Invited researcher to group " + group.name);
        return memberView(saved);
    }

    @Transactional
    public CollaborationDtos.MemberView acceptInvitation(Long id, Long memberId) {
        CollaborationMember member = getMember(id, memberId);
        member.invitationStatus = "ACCEPTED";
        member.joinedAt = LocalDate.now();
        auditService.log(AuditAction.UPDATE, "CollaborationMember", memberId, "Accepted collaboration invitation");
        return memberView(memberRepository.save(member));
    }

    @Transactional
    public void removeMember(Long id, Long memberId) {
        CollaborationMember member = getMember(id, memberId);
        memberRepository.delete(member);
        auditService.log(AuditAction.DELETE, "CollaborationMember", memberId, "Removed collaboration member");
    }

    @Transactional
    public CollaborationDtos.ActivityView addActivity(Long id, CollaborationDtos.ActivityRequest request) {
        CollaborationGroup group = getGroup(id);
        CollaborationActivity activity = new CollaborationActivity();
        activity.group = group;
        activity.title = request.title();
        activity.description = request.description();
        activity.activityDate = request.activityDate() == null ? LocalDate.now() : request.activityDate();
        activity.createdBy = currentUserOrNull();
        CollaborationActivity saved = activityRepository.save(activity);
        auditService.log(AuditAction.CREATE, "CollaborationActivity", saved.id, "Added collaboration activity " + saved.title);
        return activityView(saved);
    }

    @Transactional
    public void delete(Long id) {
        CollaborationGroup group = getGroup(id);
        groupRepository.delete(group);
        auditService.log(AuditAction.DELETE, "CollaborationGroup", id, "Deleted collaboration group " + group.name);
    }

    private void apply(CollaborationGroup group, CollaborationDtos.GroupRequest request) {
        ResearchProject project = request.projectId() == null ? null : projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("ResearchProject", request.projectId()));
        group.name = request.name();
        group.description = request.description();
        group.project = project;
        group.active = request.active();
    }

    private CollaborationGroup getGroup(Long id) {
        return groupRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("CollaborationGroup", id));
    }

    private CollaborationMember getMember(Long groupId, Long memberId) {
        CollaborationMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("CollaborationMember", memberId));
        if (!member.group.id.equals(groupId)) {
            throw new BusinessRuleException("Member does not belong to this collaboration group");
        }
        return member;
    }

    private User currentUserOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private CollaborationDtos.GroupSummary summary(CollaborationGroup group) {
        return new CollaborationDtos.GroupSummary(group.id, group.name, group.description,
                group.project == null ? null : group.project.id, group.project == null ? null : group.project.title,
                group.active, group.members.size(), group.activities.size());
    }

    private CollaborationDtos.GroupDetail detail(CollaborationGroup group) {
        List<CollaborationDtos.MemberView> members = group.members.stream().map(this::memberView).toList();
        List<CollaborationDtos.ActivityView> activities = group.activities.stream()
                .sorted((a, b) -> {
                    if (a.activityDate == null) return 1;
                    if (b.activityDate == null) return -1;
                    return b.activityDate.compareTo(a.activityDate);
                }).map(this::activityView).toList();
        return new CollaborationDtos.GroupDetail(group.id, group.name, group.description,
                group.project == null ? null : group.project.id, group.project == null ? null : group.project.title,
                group.active, members, activities);
    }

    private CollaborationDtos.MemberView memberView(CollaborationMember member) {
        return new CollaborationDtos.MemberView(member.id, member.researcher.id,
                member.researcher.firstName + " " + member.researcher.lastName, member.role, member.responsibility,
                member.invitationStatus, member.joinedAt, member.active);
    }

    private CollaborationDtos.ActivityView activityView(CollaborationActivity activity) {
        return new CollaborationDtos.ActivityView(activity.id, activity.title, activity.description, activity.activityDate);
    }
}
