package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import com.campusresearchx.crx.users.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ResearcherIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL = "admin.researcher@campusresearchx.edu";

    private Department department;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        User admin = seedUser(ADMIN_EMAIL, "Admin@123", AppRole.SUPER_ADMIN);
        department = seedDepartment("RSC", "Researcher Science");
        adminToken = loginToken(ADMIN_EMAIL, "Admin@123");
    }

    @Test
    void adminCanCreateResearcher() throws Exception {
        MvcResult result = mockMvc.perform(jsonPost("/api/researchers", adminToken, map(
                        "departmentId", department.id,
                        "employeeId", "EMP-R1001",
                        "firstName", "Ada",
                        "lastName", "Lovelace",
                        "email", "Ada.R1001@campusresearchx.edu",
                        "designation", "Professor",
                        "specialization", "Computing",
                        "researchExperienceYears", 12,
                        "status", "ACTIVE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value("EMP-R1001"))
                .andExpect(jsonPath("$.email").value("ada.r1001@campusresearchx.edu"))
                .andExpect(jsonPath("$.departmentId").value(department.id))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        long id = idOf(result);
        mockMvc.perform(jsonGet("/api/researchers/" + id, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value("EMP-R1001"));
    }

    @Test
    void duplicateEmployeeIdIsRejected() throws Exception {
        seedResearcher("EMP-R2001", "first.r2001@campusresearchx.edu", department, null, ResearcherStatus.ACTIVE);

        mockMvc.perform(jsonPost("/api/researchers", adminToken, map(
                        "departmentId", department.id,
                        "employeeId", "EMP-R2001",
                        "firstName", "Grace",
                        "lastName", "Hopper",
                        "email", "grace.r2001@campusresearchx.edu",
                        "designation", "Professor")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Employee ID already exists"));
    }

    @Test
    void invalidEmailFailsValidation() throws Exception {
        mockMvc.perform(jsonPost("/api/researchers", adminToken, map(
                        "departmentId", department.id,
                        "employeeId", "EMP-R3001",
                        "firstName", "Alan",
                        "lastName", "Turing",
                        "email", "not-an-email",
                        "designation", "Professor")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.email").exists());
    }

    @Test
    void createWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(jsonPost("/api/researchers", null, map(
                        "departmentId", department.id,
                        "employeeId", "EMP-R4001",
                        "firstName", "No",
                        "lastName", "Auth",
                        "email", "noauth.r4001@campusresearchx.edu",
                        "designation", "Professor")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createdResearcherIsQueryable() throws Exception {
        seedResearcher("EMP-R5001", "query.r5001@campusresearchx.edu", department, null, ResearcherStatus.ACTIVE);

        MvcResult result = mockMvc.perform(jsonGet("/api/researchers?search=EMP-R5001", adminToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(jsonTree(result).get("content").size()).isEqualTo(1);
        assertThat(jsonTree(result).get("content").get(0).get("employeeId").asText()).isEqualTo("EMP-R5001");
    }
}
