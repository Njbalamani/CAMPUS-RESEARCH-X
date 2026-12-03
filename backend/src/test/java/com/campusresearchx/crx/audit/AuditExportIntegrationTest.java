package com.campusresearchx.crx.audit;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuditExportIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL = "admin.audit.export@campusresearchx.edu";
    private static final String FACULTY_EMAIL = "faculty.audit.export@campusresearchx.edu";

    private String adminToken;
    private String facultyToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(ADMIN_EMAIL, "Admin@123", AppRole.SUPER_ADMIN);
        seedUser(FACULTY_EMAIL, "Faculty@123", AppRole.FACULTY_RESEARCHER);
        adminToken = loginToken(ADMIN_EMAIL, "Admin@123");
        facultyToken = loginToken(FACULTY_EMAIL, "Faculty@123");
    }

    @Test
    void adminCanExportAuditLogsAsCsv() throws Exception {
        mockMvc.perform(jsonGet("/api/audit/logs/export", adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(content().string(containsString("\"timestamp\",\"actor\",\"action\",\"entity type\"")));
    }

    @Test
    void nonAdminCannotExportAuditLogs() throws Exception {
        mockMvc.perform(jsonGet("/api/audit/logs/export", facultyToken))
                .andExpect(status().isForbidden());
    }
}
