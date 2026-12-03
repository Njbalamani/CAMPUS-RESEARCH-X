package com.campusresearchx.crx.milestones;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MilestoneIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL = "admin.milestone@campusresearchx.edu";

    private Department department;
    private ResearchProject project;
    private Researcher member;
    private Researcher nonMember;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(ADMIN_EMAIL, "Admin@123", AppRole.SUPER_ADMIN);
        department = seedDepartment("MSC", "Milestone Science");
        Researcher principalInvestigator = seedResearcher("EMP-M1001", "pi.milestone@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        member = seedResearcher("EMP-M1002", "member.milestone@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        nonMember = seedResearcher("EMP-M1003", "nonmember.milestone@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        project = seedProject("PRJ-MIT-1001", principalInvestigator, department, ProjectStatus.APPROVED);
        addMember(project, member, com.campusresearchx.crx.common.DomainEnums.ProjectMemberRole.RESEARCHER);
        adminToken = loginToken(ADMIN_EMAIL, "Admin@123");
    }

    @Test
    void createSubmitReviewAndApproveMilestone() throws Exception {
        MvcResult created = mockMvc.perform(jsonPost("/api/milestones", adminToken, map(
                        "projectId", project.id,
                        "title", "Integration Milestone",
                        "description", "Lifecycle milestone",
                        "ownerId", member.id,
                        "dueDate", LocalDate.now().plusDays(14).toString(),
                        "progressPercentage", 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.ownerId").value(member.id))
                .andReturn();
        long milestoneId = idOf(created);

        mockMvc.perform(jsonPost("/api/milestones/" + milestoneId + "/submit", adminToken, map(
                        "progressPercentage", 80)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.progressPercentage").value(80))
                .andExpect(jsonPath("$.submittedAt").exists());

        mockMvc.perform(jsonPost("/api/milestones/" + milestoneId + "/review", adminToken, map(
                        "approved", true,
                        "comments", "Accepted")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.progressPercentage").value(100))
                .andExpect(jsonPath("$.completedAt").exists());
    }

    @Test
    void overdueQueryReturnsPastDueMilestones() throws Exception {
        Milestone overdue = new Milestone();
        overdue.project = project;
        overdue.title = "Overdue Integration Milestone";
        overdue.description = "Past due milestone";
        overdue.owner = member;
        overdue.dueDate = LocalDate.now().minusDays(5);
        overdue.status = MilestoneStatus.OVERDUE;
        overdue.progressPercentage = 30;
        milestoneRepository.save(overdue);

        MvcResult result = mockMvc.perform(jsonGet("/api/milestones/overdue", adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode content = jsonTree(result).get("content");
        assertThat(content.size()).isGreaterThanOrEqualTo(1);
        boolean found = false;
        for (JsonNode node : content) {
            if ("Overdue Integration Milestone".equals(node.get("title").asText())) {
                found = true;
                assertThat(node.get("overdue").asBoolean()).isTrue();
            }
        }
        assertThat(found).isTrue();
    }

    @Test
    void nonMemberCannotOwnMilestone() throws Exception {
        mockMvc.perform(jsonPost("/api/milestones", adminToken, map(
                        "projectId", project.id,
                        "title", "Invalid Owner Milestone",
                        "ownerId", nonMember.id,
                        "dueDate", LocalDate.now().plusDays(7).toString())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Milestone owner must be a member of the project"));
    }
}
