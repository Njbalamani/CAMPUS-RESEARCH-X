package com.campusresearchx.crx.analytics;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationType;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.grants.GrantApplication;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.publications.Publication;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportingIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL = "admin.reporting@campusresearchx.edu";

    @Autowired(required = false)
    private CacheManager cacheManager;

    private Department department;
    private Researcher principalInvestigator;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(ADMIN_EMAIL, "Admin@123", AppRole.SUPER_ADMIN);
        department = seedDepartment("RPT", "Reporting Science");
        principalInvestigator = seedResearcher("EMP-RPT1001", "pi.reporting@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        adminToken = loginToken(ADMIN_EMAIL, "Admin@123");
    }

    @Test
    void dashboardReturnsDatabaseDrivenCounts() throws Exception {
        ResearchProject project = seedProject("PRJ-RPT-1001", principalInvestigator, department, ProjectStatus.APPROVED);
        seedPublication("Reporting Publication One", project);
        seedApprovedGrant("GRA-RPT-1001", project, new BigDecimal("15000.00"));
        clearCaches();

        MvcResult result = mockMvc.perform(jsonGet("/api/analytics/dashboard", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjects").value(1))
                .andExpect(jsonPath("$.activeProjects").value(1))
                .andExpect(jsonPath("$.completedProjects").value(0))
                .andExpect(jsonPath("$.pendingGrantApplications").value(0))
                .andExpect(jsonPath("$.publicationsCount").value(1))
                .andExpect(jsonPath("$.patentsCount").value(0))
                .andExpect(jsonPath("$.activeResearchers").value(1))
                .andReturn();

        JsonNode body = jsonTree(result);
        assertThat(decimal(body, "totalApprovedFunding")).isEqualByComparingTo(new BigDecimal("15000.00"));
        assertThat(body.get("departmentActivity").size()).isEqualTo(1);
        assertThat(body.get("publicationStats").get(0).get("name").asText()).isEqualTo("JOURNAL");
    }

    @Test
    void dashboardUpdatesAfterNewRecordsAreCreated() throws Exception {
        ResearchProject first = seedProject("PRJ-RPT-2001", principalInvestigator, department, ProjectStatus.APPROVED);
        seedPublication("Reporting Publication Two", first);
        clearCaches();

        MvcResult initial = mockMvc.perform(jsonGet("/api/analytics/dashboard", adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode initialBody = jsonTree(initial);
        long initialProjects = initialBody.get("totalProjects").asLong();
        long initialPublications = initialBody.get("publicationsCount").asLong();

        seedProject("PRJ-RPT-2002", principalInvestigator, department, ProjectStatus.ACTIVE);
        Publication publication = seedPublication("Reporting Publication Three", first);
        clearCaches();

        MvcResult updated = mockMvc.perform(jsonGet("/api/analytics/dashboard", adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode updatedBody = jsonTree(updated);

        assertThat(updatedBody.get("totalProjects").asLong()).isEqualTo(initialProjects + 1);
        assertThat(updatedBody.get("activeProjects").asLong()).isEqualTo(2);
        assertThat(updatedBody.get("publicationsCount").asLong()).isEqualTo(initialPublications + 1);
        assertThat(publication.id).isNotNull();
    }

    private Publication seedPublication(String title, ResearchProject project) {
        Publication publication = new Publication();
        publication.title = title;
        publication.type = PublicationType.JOURNAL;
        publication.status = PublicationStatus.PUBLISHED;
        publication.project = project;
        return publicationRepository.save(publication);
    }

    private GrantApplication seedApprovedGrant(String code, ResearchProject project, BigDecimal approvedAmount) {
        GrantApplication application = new GrantApplication();
        application.code = code;
        application.title = "Grant " + code;
        application.project = project;
        application.requestedAmount = approvedAmount;
        application.approvedAmount = approvedAmount;
        application.status = ApplicationStatus.APPROVED;
        return applicationRepository.save(application);
    }

    private void clearCaches() {
        if (cacheManager != null) {
            cacheManager.getCacheNames().forEach(name -> {
                var cache = cacheManager.getCache(name);
                if (cache != null) {
                    cache.clear();
                }
            });
        }
    }
}
