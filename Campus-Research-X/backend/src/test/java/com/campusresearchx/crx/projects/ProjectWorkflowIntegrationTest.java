package com.campusresearchx.crx.projects;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectWorkflowIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL = "admin.project@campusresearchx.edu";
    private static final String DIRECTOR_EMAIL = "director.project@campusresearchx.edu";

    private Department department;
    private Researcher principalInvestigator;
    private Researcher activeMember;
    private Researcher inactiveResearcher;
    private String adminToken;
    private String directorToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(ADMIN_EMAIL, "Admin@123", AppRole.SUPER_ADMIN);
        seedUser(DIRECTOR_EMAIL, "Director@123", AppRole.RESEARCH_DIRECTOR);
        department = seedDepartment("PCS", "Project Computer Science");
        principalInvestigator = seedResearcher("EMP-P1001", "pi.project@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        activeMember = seedResearcher("EMP-P1002", "member.project@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        inactiveResearcher = seedResearcher("EMP-P1003", "inactive.project@campusresearchx.edu",
                department, null, ResearcherStatus.INACTIVE);
        adminToken = loginToken(ADMIN_EMAIL, "Admin@123");
        directorToken = loginToken(DIRECTOR_EMAIL, "Director@123");
    }

    @Test
    void createAddMemberSubmitAndApproveWorkflow() throws Exception {
        MvcResult created = mockMvc.perform(jsonPost("/api/projects", adminToken, map(
                        "code", "PRJ-IT-1001",
                        "title", "Integration Project",
                        "abstractText", "Testing the project workflow",
                        "objectives", "Verify lifecycle",
                        "category", "APPLIED_RESEARCH",
                        "principalInvestigatorId", principalInvestigator.id,
                        "departmentId", department.id,
                        "startDate", "2026-01-01",
                        "endDate", "2026-12-31")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.code").value("PRJ-IT-1001"))
                .andReturn();
        long projectId = idOf(created);

        mockMvc.perform(jsonPost("/api/projects/" + projectId + "/members", adminToken, map(
                        "researcherId", activeMember.id,
                        "role", "RESEARCHER",
                        "responsibility", "Data collection")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.researcherId").value(activeMember.id));

        mockMvc.perform(jsonPost("/api/projects/" + projectId + "/submit", adminToken, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mockMvc.perform(jsonPost("/api/projects/" + projectId + "/approve", directorToken, map(
                        "approved", true,
                        "comments", "Approved in integration test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvals.length()").value(1))
                .andExpect(jsonPath("$.approvals[0].decision").value("APPROVED"));

        mockMvc.perform(jsonGet("/api/projects/" + projectId, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andExpect(jsonPath("$.approvalDate").exists());
    }

    @Test
    void inactiveResearcherCannotBeAddedAsMember() throws Exception {
        ResearchProject project = seedProject("PRJ-IT-1002", principalInvestigator, department, ProjectStatus.DRAFT);

        mockMvc.perform(jsonPost("/api/projects/" + project.id + "/members", adminToken, map(
                        "researcherId", inactiveResearcher.id,
                        "role", "RESEARCHER",
                        "responsibility", "Should not be allowed")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only active researchers can be assigned to a project"));
    }

    @Test
    void inactiveResearcherCannotBePrincipalInvestigator() throws Exception {
        mockMvc.perform(jsonPost("/api/projects", adminToken, map(
                        "code", "PRJ-IT-1003",
                        "title", "Invalid PI Project",
                        "abstractText", "Testing inactive PI",
                        "objectives", "Verify validation",
                        "category", "APPLIED_RESEARCH",
                        "principalInvestigatorId", inactiveResearcher.id,
                        "departmentId", department.id,
                        "startDate", "2026-01-01",
                        "endDate", "2026-12-31")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only active researchers can be assigned to a project"));
    }

    @Test
    void duplicateMemberAssignmentIsRejected() throws Exception {
        ResearchProject project = seedProject("PRJ-IT-1004", principalInvestigator, department, ProjectStatus.DRAFT);

        mockMvc.perform(jsonPost("/api/projects/" + project.id + "/members", adminToken, map(
                        "researcherId", principalInvestigator.id,
                        "role", "CO_PRINCIPAL_INVESTIGATOR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Researcher is already a project member"));
    }

    @Test
    void projectCsvExportReturnsCsvWithExpectedHeader() throws Exception {
        seedProject("PRJ-IT-1005", principalInvestigator, department, ProjectStatus.ACTIVE);

        mockMvc.perform(jsonGet("/api/projects/export", adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(content().string(containsString(
                        "\"id\",\"title\",\"status\",\"category\",\"department\",\"lead researcher\","
                                + "\"budget\",\"start date\",\"end date\",\"progress\"")))
                .andExpect(content().string(containsString("PRJ-IT-1005")));
    }
}
