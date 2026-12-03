package com.campusresearchx.crx.users;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserProfileIntegrationTest extends AbstractIntegrationTest {

    private static final String EMAIL = "faculty.profile@campusresearchx.edu";
    private static final String PASSWORD = "Faculty@123";

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(EMAIL, PASSWORD, AppRole.FACULTY_RESEARCHER);
        token = loginToken(EMAIL, PASSWORD);
    }

    @Test
    void authenticatedUserCanUpdateOwnProfile() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("fullName", "Updated Faculty Name"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.fullName").value("Updated Faculty Name"));

        mockMvc.perform(jsonGet("/api/users/me", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Faculty Name"));
    }

    @Test
    void blankProfileNameIsRejected() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(map("fullName", "   "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.fullName").exists());
    }
}
