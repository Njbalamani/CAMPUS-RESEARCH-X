package com.campusresearchx.crx.support;

import com.campusresearchx.crx.audit.AuditLogRepository;
import com.campusresearchx.crx.budgets.BudgetRepository;
import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectCategory;
import com.campusresearchx.crx.common.DomainEnums.ProjectMemberRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.departments.DepartmentRepository;
import com.campusresearchx.crx.funding.ExpenseRepository;
import com.campusresearchx.crx.funding.FundingDisbursementRepository;
import com.campusresearchx.crx.grants.GrantApplicationHistoryRepository;
import com.campusresearchx.crx.grants.GrantApplicationRepository;
import com.campusresearchx.crx.grants.GrantOpportunityRepository;
import com.campusresearchx.crx.milestones.MilestoneRepository;
import com.campusresearchx.crx.milestones.MilestoneReviewRepository;
import com.campusresearchx.crx.projects.ProjectApprovalRepository;
import com.campusresearchx.crx.projects.ProjectMember;
import com.campusresearchx.crx.projects.ProjectMemberRepository;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.publications.PublicationHistoryRepository;
import com.campusresearchx.crx.publications.PublicationRepository;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.researchers.ResearcherRepository;
import com.campusresearchx.crx.users.RoleRepository;
import com.campusresearchx.crx.users.RoleSeeder;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected RoleRepository roleRepository;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected DepartmentRepository departmentRepository;
    @Autowired
    protected ResearcherRepository researcherRepository;
    @Autowired
    protected ResearchProjectRepository projectRepository;
    @Autowired
    protected ProjectMemberRepository memberRepository;
    @Autowired
    protected ProjectApprovalRepository approvalRepository;
    @Autowired
    protected GrantOpportunityRepository opportunityRepository;
    @Autowired
    protected GrantApplicationRepository applicationRepository;
    @Autowired
    protected GrantApplicationHistoryRepository applicationHistoryRepository;
    @Autowired
    protected BudgetRepository budgetRepository;
    @Autowired
    protected ExpenseRepository expenseRepository;
    @Autowired
    protected FundingDisbursementRepository disbursementRepository;
    @Autowired
    protected MilestoneRepository milestoneRepository;
    @Autowired
    protected MilestoneReviewRepository milestoneReviewRepository;
    @Autowired
    protected PublicationRepository publicationRepository;
    @Autowired
    protected PublicationHistoryRepository publicationHistoryRepository;
    @Autowired
    protected AuditLogRepository auditLogRepository;

    @BeforeEach
    void seedRoles() {
        RoleSeeder.seed(roleRepository);
    }

    protected User seedUser(String email, String password, AppRole... roles) {
        User user = new User();
        user.email = email.toLowerCase();
        user.fullName = "Test " + email;
        user.passwordHash = passwordEncoder.encode(password);
        user.enabled = true;
        for (AppRole role : roles) {
            user.roles.add(roleRepository.findByName(role).orElseThrow());
        }
        return userRepository.save(user);
    }

    protected Department seedDepartment(String code, String name) {
        Department department = new Department();
        department.code = code;
        department.name = name;
        department.headOfDepartment = "TBA";
        department.active = true;
        return departmentRepository.save(department);
    }

    protected Researcher seedResearcher(String employeeId, String email, Department department, User user,
                                        ResearcherStatus status) {
        Researcher researcher = new Researcher();
        researcher.employeeId = employeeId;
        researcher.firstName = "Test";
        researcher.lastName = employeeId;
        researcher.email = email.toLowerCase();
        researcher.designation = "Researcher";
        researcher.status = status;
        researcher.department = department;
        researcher.user = user;
        researcher.joinedDate = LocalDate.now().minusYears(1);
        return researcherRepository.save(researcher);
    }

    protected ResearchProject seedProject(String code, Researcher principalInvestigator, Department department,
                                          ProjectStatus status) {
        ResearchProject project = new ResearchProject();
        project.code = code;
        project.title = "Project " + code;
        project.abstractText = "Abstract for " + code;
        project.objectives = "Objectives for " + code;
        project.category = ProjectCategory.APPLIED_RESEARCH;
        project.status = status;
        project.principalInvestigator = principalInvestigator;
        project.department = department;
        project.startDate = LocalDate.now().minusDays(10);
        project.endDate = LocalDate.now().plusDays(60);
        ResearchProject saved = projectRepository.save(project);
        addMember(saved, principalInvestigator, ProjectMemberRole.PRINCIPAL_INVESTIGATOR);
        return saved;
    }

    protected ProjectMember addMember(ResearchProject project, Researcher researcher, ProjectMemberRole role) {
        ProjectMember member = new ProjectMember();
        member.project = project;
        member.researcher = researcher;
        member.role = role;
        member.responsibility = "Test responsibility";
        member.joinedAt = LocalDate.now().minusDays(5);
        member.active = true;
        return memberRepository.save(member);
    }

    protected String loginToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return jsonTree(result).get("accessToken").asText();
    }

    protected MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
    }

    protected MockHttpServletRequestBuilder jsonPost(String url, String token, Object body) throws Exception {
        MockHttpServletRequestBuilder builder = post(url).contentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.content(json(body));
        }
        return builder;
    }

    protected MockHttpServletRequestBuilder jsonGet(String url, String token) {
        MockHttpServletRequestBuilder builder = get(url);
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    protected String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    protected JsonNode jsonTree(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    protected long idOf(MvcResult result) throws Exception {
        return jsonTree(result).get("id").asLong();
    }

    protected BigDecimal decimal(JsonNode node, String field) {
        return node.get(field).decimalValue();
    }

    protected static Map<String, Object> map(Object... pairs) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.put((String) pairs[i], pairs[i + 1]);
        }
        return values;
    }
}
