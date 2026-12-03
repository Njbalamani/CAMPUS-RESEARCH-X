package com.campusresearchx.crx.config;

import com.campusresearchx.crx.audit.AuditLog;
import com.campusresearchx.crx.audit.AuditLogRepository;
import com.campusresearchx.crx.budgets.Budget;
import com.campusresearchx.crx.budgets.BudgetAllocation;
import com.campusresearchx.crx.budgets.BudgetRepository;
import com.campusresearchx.crx.collaborations.CollaborationActivity;
import com.campusresearchx.crx.collaborations.CollaborationGroup;
import com.campusresearchx.crx.collaborations.CollaborationMember;
import com.campusresearchx.crx.collaborations.CollaborationGroupRepository;
import com.campusresearchx.crx.common.DomainEnums;
import com.campusresearchx.crx.common.DomainEnums.AccessLevel;
import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
import com.campusresearchx.crx.common.DomainEnums.Decision;
import com.campusresearchx.crx.common.DomainEnums.DisbursementStatus;
import com.campusresearchx.crx.common.DomainEnums.DocumentCategory;
import com.campusresearchx.crx.common.DomainEnums.ExpenseStatus;
import com.campusresearchx.crx.common.DomainEnums.InnovationStatus;
import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import com.campusresearchx.crx.common.DomainEnums.NotificationType;
import com.campusresearchx.crx.common.DomainEnums.OpportunityStatus;
import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
import com.campusresearchx.crx.common.DomainEnums.ProjectCategory;
import com.campusresearchx.crx.common.DomainEnums.ProjectMemberRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationType;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.departments.DepartmentRepository;
import com.campusresearchx.crx.documents.Document;
import com.campusresearchx.crx.documents.DocumentRepository;
import com.campusresearchx.crx.funding.Expense;
import com.campusresearchx.crx.funding.ExpenseRepository;
import com.campusresearchx.crx.funding.FundingDisbursement;
import com.campusresearchx.crx.funding.FundingDisbursementRepository;
import com.campusresearchx.crx.grants.GrantApplication;
import com.campusresearchx.crx.grants.GrantApplicationHistory;
import com.campusresearchx.crx.grants.GrantApplicationHistoryRepository;
import com.campusresearchx.crx.grants.GrantApplicationRepository;
import com.campusresearchx.crx.grants.GrantOpportunity;
import com.campusresearchx.crx.grants.GrantOpportunityRepository;
import com.campusresearchx.crx.milestones.Milestone;
import com.campusresearchx.crx.milestones.MilestoneRepository;
import com.campusresearchx.crx.notifications.Notification;
import com.campusresearchx.crx.notifications.NotificationRepository;
import com.campusresearchx.crx.patents.Innovation;
import com.campusresearchx.crx.patents.InnovationRepository;
import com.campusresearchx.crx.patents.Patent;
import com.campusresearchx.crx.patents.PatentInventor;
import com.campusresearchx.crx.patents.PatentRepository;
import com.campusresearchx.crx.projects.ProjectApproval;
import com.campusresearchx.crx.projects.ProjectApprovalRepository;
import com.campusresearchx.crx.projects.ProjectMember;
import com.campusresearchx.crx.projects.ProjectMemberRepository;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.publications.Publication;
import com.campusresearchx.crx.publications.PublicationAuthor;
import com.campusresearchx.crx.publications.PublicationRepository;
import com.campusresearchx.crx.researchers.ResearchExperience;
import com.campusresearchx.crx.researchers.ResearchQualification;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.researchers.ResearcherRepository;
import com.campusresearchx.crx.users.Role;
import com.campusresearchx.crx.users.RoleRepository;
import com.campusresearchx.crx.users.RoleSeeder;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@Profile({"local", "dev"})
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final ResearcherRepository researcherRepository;
    private final ResearchProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final ProjectApprovalRepository approvalRepository;
    private final GrantOpportunityRepository opportunityRepository;
    private final GrantApplicationRepository applicationRepository;
    private final GrantApplicationHistoryRepository applicationHistoryRepository;
    private final BudgetRepository budgetRepository;
    private final FundingDisbursementRepository disbursementRepository;
    private final ExpenseRepository expenseRepository;
    private final MilestoneRepository milestoneRepository;
    private final PublicationRepository publicationRepository;
    private final InnovationRepository innovationRepository;
    private final PatentRepository patentRepository;
    private final CollaborationGroupRepository collaborationRepository;
    private final DocumentRepository documentRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final String storagePath;

    public DataSeeder(RoleRepository roleRepository, UserRepository userRepository, DepartmentRepository departmentRepository,
                      ResearcherRepository researcherRepository, ResearchProjectRepository projectRepository,
                      ProjectMemberRepository memberRepository, ProjectApprovalRepository approvalRepository,
                      GrantOpportunityRepository opportunityRepository, GrantApplicationRepository applicationRepository,
                      GrantApplicationHistoryRepository applicationHistoryRepository, BudgetRepository budgetRepository,
                      FundingDisbursementRepository disbursementRepository, ExpenseRepository expenseRepository,
                      MilestoneRepository milestoneRepository, PublicationRepository publicationRepository,
                      InnovationRepository innovationRepository, PatentRepository patentRepository,
                      CollaborationGroupRepository collaborationRepository, DocumentRepository documentRepository,
                      NotificationRepository notificationRepository, AuditLogRepository auditLogRepository,
                      PasswordEncoder passwordEncoder, @Value("${app.documents.storage-path}") String storagePath) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.researcherRepository = researcherRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.approvalRepository = approvalRepository;
        this.opportunityRepository = opportunityRepository;
        this.applicationRepository = applicationRepository;
        this.applicationHistoryRepository = applicationHistoryRepository;
        this.budgetRepository = budgetRepository;
        this.disbursementRepository = disbursementRepository;
        this.expenseRepository = expenseRepository;
        this.milestoneRepository = milestoneRepository;
        this.publicationRepository = publicationRepository;
        this.innovationRepository = innovationRepository;
        this.patentRepository = patentRepository;
        this.collaborationRepository = collaborationRepository;
        this.documentRepository = documentRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.storagePath = storagePath;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        RoleSeeder.seed(roleRepository);
        User admin = user("admin@campusresearchx.edu", "Dr. Alan Superintendent", "Admin@123", AppRole.SUPER_ADMIN);
        User director = user("director@campusresearchx.edu", "Dr. Maya Director", "Director@123", AppRole.RESEARCH_DIRECTOR);
        User coordinator = user("coordinator@campusresearchx.edu", "Grace Coordinator", "Coordinator@123", AppRole.RESEARCH_COORDINATOR);
        User finance = user("finance@campusresearchx.edu", "Fiona Finance", "Finance@123", AppRole.FINANCE_OFFICER);
        User faculty = user("faculty@campusresearchx.edu", "Dr. Asha Menon", "Faculty@123", AppRole.FACULTY_RESEARCHER);
        User pi = user("pi@campusresearchx.edu", "Dr. Rajesh Kumar", "Pi@12345", AppRole.PRINCIPAL_INVESTIGATOR);
        User collaborator = user("collaborator@campusresearchx.edu", "Dr. Priya Nair", "Collab@123", AppRole.EXTERNAL_RESEARCH_COLLABORATOR);

        Department cse = department("Computer Science", "CSE", "Artificial intelligence, data science and cybersecurity");
        Department ece = department("Electronics and Communication", "ECE", "Embedded systems, sensors and communications");
        Department bio = department("Biotechnology", "BIO", "Bioinformatics, biomaterials and bioassays");
        department("Mechanical Engineering", "MECH", "Manufacturing and robotics");
        department("Management Studies", "MGMT", "Innovation, entrepreneurship and policy");

        Researcher r1 = researcher("EMP-1001", "Asha", "Menon", "asha.menon@campusresearchx.edu", "Professor",
                "Artificial Intelligence", "0000-0001-1234-5678", 18, cse, faculty);
        Researcher r2 = researcher("EMP-1002", "Rajesh", "Kumar", "rajesh.kumar@campusresearchx.edu", "Associate Professor",
                "Wireless Sensor Networks", "0000-0002-2345-6789", 12, ece, pi);
        Researcher r3 = researcher("EMP-1003", "Priya", "Nair", "priya.nair@campusresearchx.edu", "Assistant Professor",
                "Bioinformatics", "0000-0003-3456-7890", 8, bio, collaborator);
        Researcher r4 = researcher("EMP-1004", "Karthik", "Rao", "karthik.rao@campusresearchx.edu", "Research Assistant",
                "Data Engineering", null, 3, cse, null);
        qualification(r1, "PhD Computer Science", "Campus University", 2010, 2014, "First Class");
        qualification(r2, "PhD Electronics", "Institute of Technology", 2011, 2015, "Distinction");
        experience(r1, "Campus University", "Professor", LocalDate.of(2015, 7, 1), null, "Leading AI research initiatives");
        experience(r2, "Institute of Technology", "Associate Professor", LocalDate.of(2016, 1, 1), null, "Sensor network research");

        ResearchProject p1 = project("PRJ-2026-0001", "AI-Driven Campus Health Analytics", "Applied machine learning for student wellness prediction",
                "Build privacy-preserving analytics and an early-warning dashboard", ProjectCategory.APPLIED_RESEARCH,
                ProjectStatus.ACTIVE, r1, cse, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 12, 31), director);
        ResearchProject p2 = project("PRJ-2026-0002", "Smart Irrigation Sensor Network", "Low-power sensor network for precision irrigation",
                "Design and deploy a low-power irrigation monitoring prototype", ProjectCategory.ENGINEERING,
                ProjectStatus.APPROVED, r2, ece, LocalDate.of(2026, 3, 1), LocalDate.of(2027, 2, 28), director);
        ResearchProject p3 = project("PRJ-2026-0003", "Low-Cost Bioassay Platform", "Affordable bioassay platform for rural clinics",
                "Develop a low-cost portable assay device and validate field usability", ProjectCategory.BASIC_RESEARCH,
                ProjectStatus.SUBMITTED, r3, bio, LocalDate.of(2026, 6, 1), LocalDate.of(2027, 5, 31), null);
        member(p1, r2, ProjectMemberRole.CO_PRINCIPAL_INVESTIGATOR, "Sensor data integration");
        member(p1, r4, ProjectMemberRole.RESEARCH_ASSISTANT, "Data pipelines");
        member(p2, r1, ProjectMemberRole.CO_PRINCIPAL_INVESTIGATOR, "Analytics support");
        member(p3, r4, ProjectMemberRole.RESEARCHER, "Assay data analysis");

        GrantOpportunity o1 = opportunity("OPP-2026-0001", "National Research Foundation Grant", "National Research Foundation",
                "Research infrastructure and investigator grants", "Open to faculty researchers", new BigDecimal("2500000.00"),
                LocalDate.of(2026, 1, 1), LocalDate.now().plusDays(45));
        GrantOpportunity o2 = opportunity("OPP-2026-0002", "Industry Innovation Fund", "Innovation Industries Ltd",
                "Applied innovation and prototype development", "Industry-academia collaboration teams", new BigDecimal("750000.00"),
                LocalDate.of(2026, 2, 1), LocalDate.now().plusDays(90));
        GrantApplication g1 = application("GRA-2026-0001", "Campus Health Analytics Scale-Up", p1, o1,
                new BigDecimal("85000.00"), ApplicationStatus.APPROVED, faculty, director, new BigDecimal("85000.00"), 92);
        GrantApplication g2 = application("GRA-2026-0002", "Smart Irrigation Field Trial", p2, o2,
                new BigDecimal("50000.00"), ApplicationStatus.SUBMITTED, pi, null, null, null);
        applicationHistory(g1, ApplicationStatus.DRAFT, ApplicationStatus.SUBMITTED, "SUBMITTED", faculty);
        applicationHistory(g1, ApplicationStatus.SUBMITTED, ApplicationStatus.APPROVED, "APPROVED", director);
        applicationHistory(g2, ApplicationStatus.DRAFT, ApplicationStatus.SUBMITTED, "SUBMITTED", pi);

        Budget b1 = budget(p1, new BigDecimal("85000.00"), new BigDecimal("85000.00"), finance);
        allocation(b1, "Equipment", "Sensors and servers", new BigDecimal("35000.00"), finance);
        allocation(b1, "Personnel", "Research assistant stipends", new BigDecimal("30000.00"), finance);
        allocation(b1, "Travel", "Field visits and conferences", new BigDecimal("20000.00"), finance);
        Budget b2 = budget(p2, new BigDecimal("50000.00"), new BigDecimal("25000.00"), finance);
        allocation(b2, "Prototype", "Prototype components", new BigDecimal("25000.00"), finance);
        disbursement(b1, "DIS-2026-0001", new BigDecimal("30000.00"), DisbursementStatus.PAID, finance, LocalDate.now().minusDays(40));
        disbursement(b1, "DIS-2026-0002", new BigDecimal("10000.00"), DisbursementStatus.PENDING, null, LocalDate.now().plusDays(10));
        expense(b1, "Equipment", "GPU server", new BigDecimal("12500.00"), ExpenseStatus.APPROVED, finance, r4);
        expense(b1, "Travel", "Regional conference", new BigDecimal("8000.00"), ExpenseStatus.PAID, finance, r1);
        expense(b1, "Supplies", "Survey materials", new BigDecimal("5000.00"), ExpenseStatus.SUBMITTED, null, r4);

        milestone(p1, "Ethics approval and data dictionary", "Complete ethics approval and finalize data dictionary", r1,
                LocalDate.now().minusDays(60), MilestoneStatus.APPROVED, 100);
        milestone(p1, "Model prototype", "Deliver initial machine learning prototype", r2,
                LocalDate.now().plusDays(12), MilestoneStatus.IN_PROGRESS, 65);
        milestone(p1, "Pilot deployment", "Deploy dashboard to two campus clinics", r4,
                LocalDate.now().plusDays(45), MilestoneStatus.PENDING, 0);
        milestone(p2, "Sensor hardware selection", "Finalize sensor hardware", r2,
                LocalDate.now().minusDays(5), MilestoneStatus.OVERDUE, 30);

        publication("AI-Based Early Warning for Student Wellness", "Journal of Campus Health Informatics", null,
                PublicationType.JOURNAL, PublicationStatus.PUBLISHED, p1, r1, "10.1000/crx.2026.001", LocalDate.now().minusDays(30));
        publication("Privacy-Preserving Analytics for Universities", "International Conference on Research Data", null,
                PublicationType.CONFERENCE, PublicationStatus.APPROVED, p1, r2, "10.1000/crx.2026.002", LocalDate.now().plusDays(20));
        publication("Bioassay Calibration Methods", "Journal of Bioengineering", null,
                PublicationType.JOURNAL, PublicationStatus.SUBMITTED, p3, r3, "10.1000/crx.2026.003", null);

        Innovation innovation1 = innovation("Adaptive Campus Energy Controller", "AI controller for building energy optimization",
                "Energy Systems", InnovationStatus.REGISTERED, p1, faculty);
        Patent patent1 = patent(innovation1, "PAT-2026-0001", "Adaptive campus energy control system",
                "A machine learning system for adaptive energy control", "US", "USPTO",
                LocalDate.now().minusDays(7000), LocalDate.now().minusDays(200), LocalDate.now().plusDays(60), PatentStatus.GRANTED);
        patentInventor(patent1, r1, 1, "Core algorithm design");
        Innovation innovation2 = innovation("Portable Bioassay Reader", "Low-cost portable reader for rural clinics",
                "Medical Devices", InnovationStatus.PROTOTYPE, p3, collaborator);
        patent(innovation2, "PAT-2026-0002", "Portable bioassay reader assembly",
                "Portable reader with reusable optical assembly", "EP", "EPO",
                LocalDate.now().minusDays(120), null, LocalDate.now().plusYears(20), PatentStatus.FILED);

        CollaborationGroup group = new CollaborationGroup();
        group.name = "Campus Wellness Analytics Group";
        group.description = "Cross-department collaboration for wellness analytics";
        group.project = p1;
        group.createdBy = coordinator;
        group.active = true;
        collaborationRepository.save(group);
        CollaborationMember cm1 = new CollaborationMember();
        cm1.group = group;
        cm1.researcher = r1;
        cm1.role = "Lead";
        cm1.responsibility = "Analytics coordination";
        cm1.invitationStatus = "ACCEPTED";
        cm1.joinedAt = LocalDate.now().minusDays(30);
        group.members.add(cm1);
        collaborationRepository.save(group);
        CollaborationActivity activity = new CollaborationActivity();
        activity.group = group;
        activity.title = "Kickoff workshop";
        activity.description = "Aligned on data governance and model scope";
        activity.activityDate = LocalDate.now().minusDays(25);
        activity.createdBy = coordinator;
        group.activities.add(activity);
        collaborationRepository.save(group);

        seedDocument(p1, admin);
        notification(admin, "Welcome to CampusResearchX", "Your administrator account is ready.", NotificationType.SYSTEM);
        notification(director, "Grant approval pending", "Application GRA-2026-0002 is awaiting review.", NotificationType.GRANT_DECISION);
        audit("CREATE", "System", "seed", admin.email, "Seeded synthetic research data");
    }

    private User user(String email, String fullName, String password, AppRole role) {
        User user = new User();
        user.email = email;
        user.fullName = fullName;
        user.passwordHash = passwordEncoder.encode(password);
        user.enabled = true;
        user.roles.add(roleRepository.findByName(role).orElseThrow());
        return userRepository.save(user);
    }

    private Department department(String name, String code, String description) {
        Department department = new Department();
        department.name = name;
        department.code = code;
        department.description = description;
        department.headOfDepartment = "TBA";
        department.active = true;
        return departmentRepository.save(department);
    }

    private Researcher researcher(String employeeId, String firstName, String lastName, String email, String designation,
                                  String specialization, String orcid, int experience, Department department, User user) {
        Researcher researcher = new Researcher();
        researcher.employeeId = employeeId;
        researcher.firstName = firstName;
        researcher.lastName = lastName;
        researcher.email = email;
        researcher.designation = designation;
        researcher.specialization = specialization;
        researcher.orcidId = orcid;
        researcher.researchExperienceYears = experience;
        researcher.highestQualification = "PhD";
        researcher.joinedDate = LocalDate.now().minusYears(Math.max(1, experience - 10));
        researcher.status = ResearcherStatus.ACTIVE;
        researcher.department = department;
        researcher.user = user;
        return researcherRepository.save(researcher);
    }

    private void qualification(Researcher researcher, String degree, String institution, Integer start, Integer end, String grade) {
        ResearchQualification qualification = new ResearchQualification();
        qualification.researcher = researcher;
        qualification.degree = degree;
        qualification.institution = institution;
        qualification.startYear = start;
        qualification.endYear = end;
        qualification.grade = grade;
        researcher.qualifications.add(qualification);
        researcherRepository.save(researcher);
    }

    private void experience(Researcher researcher, String employer, String position, LocalDate start, LocalDate end, String description) {
        ResearchExperience experience = new ResearchExperience();
        experience.researcher = researcher;
        experience.employer = employer;
        experience.position = position;
        experience.startDate = start;
        experience.endDate = end;
        experience.description = description;
        researcher.experiences.add(experience);
        researcherRepository.save(researcher);
    }

    private ResearchProject project(String code, String title, String abstractText, String objectives, ProjectCategory category,
                                    ProjectStatus status, Researcher pi, Department department, LocalDate start, LocalDate end,
                                    User approver) {
        ResearchProject project = new ResearchProject();
        project.code = code;
        project.title = title;
        project.abstractText = abstractText;
        project.objectives = objectives;
        project.category = category;
        project.status = status;
        project.principalInvestigator = pi;
        project.department = department;
        project.startDate = start;
        project.endDate = end;
        if (approver != null) {
            project.approvalDate = Instant.now().minusSeconds(864000);
        }
        ResearchProject saved = projectRepository.save(project);
        member(saved, pi, ProjectMemberRole.PRINCIPAL_INVESTIGATOR, "Principal investigator");
        if (approver != null) {
            ProjectApproval approval = new ProjectApproval();
            approval.project = saved;
            approval.reviewer = approver;
            approval.decision = Decision.APPROVED;
            approval.comments = "Approved for implementation";
            approval.decidedAt = Instant.now().minusSeconds(864000);
            approvalRepository.save(approval);
        }
        return saved;
    }

    private void member(ResearchProject project, Researcher researcher, ProjectMemberRole role, String responsibility) {
        ProjectMember member = new ProjectMember();
        member.project = project;
        member.researcher = researcher;
        member.role = role;
        member.responsibility = responsibility;
        member.joinedAt = project.startDate;
        member.active = true;
        memberRepository.save(member);
    }

    private GrantOpportunity opportunity(String code, String title, String organization, String description, String eligibility,
                                         BigDecimal amount, LocalDate opening, LocalDate deadline) {
        GrantOpportunity opportunity = new GrantOpportunity();
        opportunity.code = code;
        opportunity.title = title;
        opportunity.fundingOrganization = organization;
        opportunity.description = description;
        opportunity.eligibility = eligibility;
        opportunity.totalFundingAvailable = amount;
        opportunity.currency = "USD";
        opportunity.openingDate = opening;
        opportunity.deadline = deadline;
        opportunity.status = OpportunityStatus.OPEN;
        return opportunityRepository.save(opportunity);
    }

    private GrantApplication application(String code, String title, ResearchProject project, GrantOpportunity opportunity,
                                         BigDecimal requested, ApplicationStatus status, User submitter, User evaluator,
                                         BigDecimal approved, Integer score) {
        GrantApplication application = new GrantApplication();
        application.code = code;
        application.title = title;
        application.summary = "Funding request for " + project.title;
        application.requestedAmount = requested;
        application.project = project;
        application.opportunity = opportunity;
        application.status = status;
        application.submittedByUser = submitter;
        application.evaluatedBy = evaluator;
        application.approvedAmount = approved;
        application.evaluationScore = score;
        application.evaluationComments = score == null ? null : "Strong proposal with clear outcomes";
        application.submittedAt = status == ApplicationStatus.DRAFT ? null : Instant.now().minusSeconds(172800);
        application.evaluatedAt = score == null ? null : Instant.now().minusSeconds(86400);
        return applicationRepository.save(application);
    }

    private void applicationHistory(GrantApplication application, ApplicationStatus from, ApplicationStatus to,
                                    String action, User actor) {
        GrantApplicationHistory history = new GrantApplicationHistory();
        history.application = application;
        history.fromStatus = from;
        history.toStatus = to;
        history.action = action;
        history.actor = actor;
        history.occurredAt = Instant.now().minusSeconds(86400);
        applicationHistoryRepository.save(history);
    }

    private Budget budget(ResearchProject project, BigDecimal total, BigDecimal allocated, User approver) {
        Budget budget = new Budget();
        budget.project = project;
        budget.totalAmount = total;
        budget.allocatedAmount = allocated;
        budget.currency = "USD";
        budget.status = DomainEnums.BudgetStatus.ACTIVE;
        budget.approvedBy = approver;
        budget.approvedAt = Instant.now().minusSeconds(172800);
        budget.notes = "Synthetic approved budget";
        return budgetRepository.save(budget);
    }

    private void allocation(Budget budget, String category, String description, BigDecimal amount, User allocator) {
        BudgetAllocation allocation = new BudgetAllocation();
        allocation.budget = budget;
        allocation.category = category;
        allocation.description = description;
        allocation.amount = amount;
        allocation.allocatedAt = Instant.now().minusSeconds(172800);
        allocation.allocatedBy = allocator;
        budget.allocations.add(allocation);
        budgetRepository.save(budget);
    }

    private void disbursement(Budget budget, String reference, BigDecimal amount, DisbursementStatus status,
                              User approver, LocalDate date) {
        FundingDisbursement disbursement = new FundingDisbursement();
        disbursement.budget = budget;
        disbursement.reference = reference;
        disbursement.amount = amount;
        disbursement.status = status;
        disbursement.approvedBy = approver;
        disbursement.approvedAt = approver == null ? null : Instant.now().minusSeconds(172800);
        disbursement.scheduledDate = date;
        disbursement.paidDate = status == DisbursementStatus.PAID ? date : null;
        disbursement.remarks = "Synthetic disbursement";
        disbursementRepository.save(disbursement);
    }

    private void expense(Budget budget, String category, String description, BigDecimal amount, ExpenseStatus status,
                         User approver, Researcher submitter) {
        Expense expense = new Expense();
        expense.budget = budget;
        expense.category = category;
        expense.description = description;
        expense.amount = amount;
        expense.status = status;
        expense.expenseDate = LocalDate.now().minusDays(20);
        expense.approvedBy = approver;
        expense.approvedAt = approver == null ? null : Instant.now().minusSeconds(172800);
        expense.submittedBy = submitter == null ? null : submitter.user;
        expense.remarks = "Synthetic expense";
        expenseRepository.save(expense);
    }

    private void milestone(ResearchProject project, String title, String description, Researcher owner,
                           LocalDate dueDate, MilestoneStatus status, int progress) {
        Milestone milestone = new Milestone();
        milestone.project = project;
        milestone.title = title;
        milestone.description = description;
        milestone.owner = owner;
        milestone.dueDate = dueDate;
        milestone.status = status;
        milestone.progressPercentage = progress;
        if (status == MilestoneStatus.APPROVED) {
            milestone.completedAt = Instant.now().minusSeconds(172800);
            milestone.submittedAt = Instant.now().minusSeconds(259200);
        }
        milestoneRepository.save(milestone);
    }

    private void publication(String title, String journal, String conference, PublicationType type, PublicationStatus status,
                             ResearchProject project, Researcher author, String doi, LocalDate publicationDate) {
        Publication publication = new Publication();
        publication.title = title;
        publication.abstractText = "Synthetic publication record for " + title;
        publication.type = type;
        publication.journalName = journal;
        publication.conferenceName = conference;
        publication.doi = doi;
        publication.url = "https://doi.org/" + doi;
        publication.status = status;
        publication.project = project;
        publication.publicationDate = publicationDate;
        publication.submittedAt = Instant.now().minusSeconds(259200);
        publication.approvedAt = status == PublicationStatus.DRAFT || status == PublicationStatus.SUBMITTED ? null : Instant.now().minusSeconds(172800);
        Publication saved = publicationRepository.save(publication);
        PublicationAuthor publicationAuthor = new PublicationAuthor();
        publicationAuthor.publication = saved;
        publicationAuthor.researcher = author;
        publicationAuthor.authorOrder = 1;
        publicationAuthor.correspondingAuthor = true;
        saved.authors.add(publicationAuthor);
        publicationRepository.save(saved);
    }

    private Innovation innovation(String title, String description, String category, InnovationStatus status,
                                  ResearchProject project, User creator) {
        Innovation innovation = new Innovation();
        innovation.title = title;
        innovation.description = description;
        innovation.category = category;
        innovation.status = status;
        innovation.registrationDate = LocalDate.now().minusDays(90);
        innovation.project = project;
        innovation.createdBy = creator;
        return innovationRepository.save(innovation);
    }

    private Patent patent(Innovation innovation, String applicationNumber, String title, String abstractText,
                          String jurisdiction, String office, LocalDate filing, LocalDate grant, LocalDate expiry, PatentStatus status) {
        Patent patent = new Patent();
        patent.innovation = innovation;
        patent.applicationNumber = applicationNumber;
        patent.title = title;
        patent.abstractText = abstractText;
        patent.jurisdiction = jurisdiction;
        patent.patentOffice = office;
        patent.filingDate = filing;
        patent.grantDate = grant;
        patent.expiryDate = expiry;
        patent.status = status;
        return patentRepository.save(patent);
    }

    private void patentInventor(Patent patent, Researcher researcher, int order, String contribution) {
        PatentInventor inventor = new PatentInventor();
        inventor.patent = patent;
        inventor.researcher = researcher;
        inventor.inventorOrder = order;
        inventor.contribution = contribution;
        patent.inventors.add(inventor);
        patentRepository.save(patent);
    }

    private void seedDocument(ResearchProject project, User uploader) {
        try {
            Path directory = Paths.get(storagePath).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            UUID id = UUID.randomUUID();
            Path file = directory.resolve(id.toString());
            Files.writeString(file, "Synthetic research proposal for " + project.title + "\nObjectives: " + project.objectives);
            Document document = new Document();
            document.id = id;
            document.name = "proposal.txt";
            document.originalFileName = "research-proposal.txt";
            document.contentType = "text/plain";
            document.fileSize = Files.size(file);
            document.storagePath = file.toString();
            document.checksum = "synthetic-seed";
            document.category = DocumentCategory.PROPOSAL;
            document.entityType = "ResearchProject";
            document.entityId = String.valueOf(project.id);
            document.accessLevel = AccessLevel.INTERNAL;
            document.version = 1;
            document.versionGroupId = id;
            document.active = true;
            document.uploadedBy = uploader;
            document.uploadedAt = Instant.now();
            documentRepository.save(document);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to seed document", ex);
        }
    }

    private void notification(User recipient, String title, String message, NotificationType type) {
        Notification notification = new Notification();
        notification.recipient = recipient;
        notification.title = title;
        notification.message = message;
        notification.type = type;
        notification.createdAt = Instant.now();
        notificationRepository.save(notification);
    }

    private void audit(String action, String entityType, String entityId, String actor, String details) {
        AuditLog log = new AuditLog();
        log.action = action;
        log.entityType = entityType;
        log.entityId = entityId;
        log.actorEmail = actor;
        log.details = details;
        log.occurredAt = Instant.now();
        auditLogRepository.save(log);
    }
}
