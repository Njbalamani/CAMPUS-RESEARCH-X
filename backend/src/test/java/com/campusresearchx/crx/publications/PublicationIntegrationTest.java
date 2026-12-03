package com.campusresearchx.crx.publications;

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

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicationIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL = "admin.publication@campusresearchx.edu";

    private Department department;
    private ResearchProject project;
    private Researcher author;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(ADMIN_EMAIL, "Admin@123", AppRole.SUPER_ADMIN);
        department = seedDepartment("PSC", "Publication Science");
        author = seedResearcher("EMP-PUB1001", "author.publication@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        project = seedProject("PRJ-PUB-1001", author, department, ProjectStatus.APPROVED);
        adminToken = loginToken(ADMIN_EMAIL, "Admin@123");
    }

    @Test
    void createAddAuthorSubmitApproveAndPublishPublication() throws Exception {
        MvcResult created = mockMvc.perform(jsonPost("/api/publications", adminToken, map(
                        "title", "Integration Publication",
                        "abstractText", "An integration test publication",
                        "type", "JOURNAL",
                        "journalName", "Journal of Testing",
                        "doi", "10.1234/it.pub.1001",
                        "projectId", project.id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        long publicationId = idOf(created);

        mockMvc.perform(jsonPost("/api/publications/" + publicationId + "/authors", adminToken, map(
                        "researcherId", author.id,
                        "authorOrder", 1,
                        "correspondingAuthor", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.researcherId").value(author.id))
                .andExpect(jsonPath("$.correspondingAuthor").value(true));

        mockMvc.perform(jsonPost("/api/publications/" + publicationId + "/submit", adminToken, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.history[0].action").value("SUBMITTED"));

        mockMvc.perform(jsonPost("/api/publications/" + publicationId + "/approve", adminToken, map(
                        "approved", true,
                        "comments", "Approved in integration test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(jsonPost("/api/publications/" + publicationId + "/publish", adminToken, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publicationDate").exists());

        mockMvc.perform(jsonGet("/api/publications/" + publicationId, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.authors.length()").value(1))
                .andExpect(jsonPath("$.history.length()").value(4))
                .andExpect(jsonPath("$.history[0].action").value("PUBLISHED"));
    }

    @Test
    void publicationWithoutAuthorsCannotBeSubmitted() throws Exception {
        MvcResult created = mockMvc.perform(jsonPost("/api/publications", adminToken, map(
                        "title", "No Author Publication",
                        "type", "CONFERENCE",
                        "conferenceName", "Testing Conference",
                        "doi", "10.1234/it.pub.1002")))
                .andExpect(status().isOk())
                .andReturn();
        long publicationId = idOf(created);

        mockMvc.perform(jsonPost("/api/publications/" + publicationId + "/submit", adminToken, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A publication must have at least one author"));
    }
}
