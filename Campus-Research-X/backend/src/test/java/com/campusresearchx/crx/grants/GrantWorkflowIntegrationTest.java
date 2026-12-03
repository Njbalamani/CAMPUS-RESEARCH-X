package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GrantWorkflowIntegrationTest extends AbstractIntegrationTest {

    private static final String DIRECTOR_EMAIL = "director.grant@campusresearchx.edu";

    private Department department;
    private Researcher principalInvestigator;
    private ResearchProject project;
    private String directorToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(DIRECTOR_EMAIL, "Director@123", AppRole.RESEARCH_DIRECTOR);
        department = seedDepartment("GSC", "Grant Science");
        principalInvestigator = seedResearcher("EMP-G1001", "pi.grant@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        project = seedProject("PRJ-GIT-1001", principalInvestigator, department, ProjectStatus.APPROVED);
        directorToken = loginToken(DIRECTOR_EMAIL, "Director@123");
    }

    @Test
    void opportunityApplicationSubmitEvaluateAndApproveWorkflow() throws Exception {
        MvcResult opportunity = mockMvc.perform(jsonPost("/api/grant-opportunities", directorToken, map(
                        "code", "OPP-IT-1001",
                        "title", "Integration Grant",
                        "fundingOrganization", "Test Foundation",
                        "description", "Grant for integration testing",
                        "totalFundingAvailable", 100000,
                        "currency", "USD",
                        "openingDate", "2026-01-01",
                        "deadline", "2027-01-01",
                        "status", "OPEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long opportunityId = idOf(opportunity);

        MvcResult application = mockMvc.perform(jsonPost("/api/grant-applications", directorToken, map(
                        "code", "GRA-IT-1001",
                        "projectId", project.id,
                        "opportunityId", opportunityId,
                        "title", "Integration Application",
                        "summary", "Application for testing",
                        "requestedAmount", 60000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        long applicationId = idOf(application);

        mockMvc.perform(jsonPost("/api/grant-applications/" + applicationId + "/submit", directorToken, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mockMvc.perform(jsonPost("/api/grant-applications/" + applicationId + "/evaluate", directorToken, map(
                        "approved", true,
                        "score", 88,
                        "comments", "Strong application",
                        "approvedAmount", 50000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.evaluationScore").value(88))
                .andExpect(jsonPath("$.evaluatedAt").exists());

        MvcResult detail = mockMvc.perform(jsonGet("/api/grant-applications/" + applicationId, directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.opportunityId").value(opportunityId))
                .andReturn();

        assertThat(decimal(jsonTree(detail), "approvedAmount")).isEqualByComparingTo(new BigDecimal("50000"));
        assertThat(decimal(jsonTree(detail), "requestedAmount")).isEqualByComparingTo(new BigDecimal("60000"));
    }

    @Test
    void approvedAmountAboveRequestedAmountIsRejected() throws Exception {
        MvcResult opportunity = mockMvc.perform(jsonPost("/api/grant-opportunities", directorToken, map(
                        "code", "OPP-IT-1002",
                        "title", "Over Approval Grant",
                        "fundingOrganization", "Test Foundation",
                        "deadline", "2027-01-01",
                        "status", "OPEN")))
                .andExpect(status().isOk())
                .andReturn();
        long opportunityId = idOf(opportunity);

        MvcResult application = mockMvc.perform(jsonPost("/api/grant-applications", directorToken, map(
                        "code", "GRA-IT-1002",
                        "projectId", project.id,
                        "opportunityId", opportunityId,
                        "title", "Over Approval Application",
                        "requestedAmount", 20000)))
                .andExpect(status().isOk())
                .andReturn();
        long applicationId = idOf(application);

        mockMvc.perform(jsonPost("/api/grant-applications/" + applicationId + "/submit", directorToken, null))
                .andExpect(status().isOk());

        mockMvc.perform(jsonPost("/api/grant-applications/" + applicationId + "/evaluate", directorToken, map(
                        "approved", true,
                        "score", 90,
                        "approvedAmount", 30000)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Approved amount cannot exceed requested amount"));
    }
}
