package com.campusresearchx.crx.funding;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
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

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FundingWorkflowIntegrationTest extends AbstractIntegrationTest {

    private static final String FINANCE_EMAIL = "finance.funding@campusresearchx.edu";

    private Department department;
    private Researcher principalInvestigator;
    private ResearchProject project;
    private String financeToken;

    @BeforeEach
    void setUp() throws Exception {
        seedUser(FINANCE_EMAIL, "Finance@123", AppRole.FINANCE_OFFICER);
        department = seedDepartment("FSC", "Funding Science");
        principalInvestigator = seedResearcher("EMP-F1001", "pi.funding@campusresearchx.edu",
                department, null, ResearcherStatus.ACTIVE);
        project = seedProject("PRJ-FIT-1001", principalInvestigator, department, ProjectStatus.APPROVED);
        financeToken = loginToken(FINANCE_EMAIL, "Finance@123");
    }

    @Test
    void budgetExpenseApprovalAndUtilizationWorkflow() throws Exception {
        MvcResult budget = mockMvc.perform(jsonPost("/api/budgets", financeToken, map(
                        "projectId", project.id,
                        "totalAmount", 100000,
                        "currency", "USD",
                        "notes", "Integration budget")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        long budgetId = idOf(budget);

        mockMvc.perform(jsonPost("/api/budgets/" + budgetId + "/approve", financeToken, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        MvcResult expense = mockMvc.perform(jsonPost("/api/budgets/" + budgetId + "/expenses", financeToken, map(
                        "category", "Equipment",
                        "description", "Laptop for researcher",
                        "amount", 25000,
                        "expenseDate", "2026-02-01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();
        long expenseId = idOf(expense);

        mockMvc.perform(jsonPost("/api/funding/expenses/" + expenseId + "/approve", financeToken, map(
                        "approved", true,
                        "remarks", "Approved in integration test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        MvcResult utilization = mockMvc.perform(jsonGet("/api/funding/utilization/" + project.id, financeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(project.id))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        JsonNode body = jsonTree(utilization);
        assertThat(decimal(body, "totalAmount")).isEqualByComparingTo(new BigDecimal("100000"));
        assertThat(decimal(body, "approvedExpenses")).isEqualByComparingTo(new BigDecimal("25000"));
        assertThat(decimal(body, "totalUtilized")).isEqualByComparingTo(new BigDecimal("25000"));
        assertThat(decimal(body, "remainingAmount")).isEqualByComparingTo(new BigDecimal("75000"));
        assertThat(decimal(body, "utilizationPercentage")).isEqualByComparingTo(new BigDecimal("25.00"));
    }

    @Test
    void expenseCannotExceedRemainingBudget() throws Exception {
        MvcResult budget = mockMvc.perform(jsonPost("/api/budgets", financeToken, map(
                        "projectId", project.id,
                        "totalAmount", 1000)))
                .andExpect(status().isOk())
                .andReturn();
        long budgetId = idOf(budget);

        mockMvc.perform(jsonPost("/api/budgets/" + budgetId + "/approve", financeToken, null))
                .andExpect(status().isOk());

        mockMvc.perform(jsonPost("/api/budgets/" + budgetId + "/expenses", financeToken, map(
                        "category", "Equipment",
                        "description", "Too expensive",
                        "amount", 1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Expense exceeds the remaining budget"));
    }

    @Test
    void expenseCreationRequiresActiveBudget() throws Exception {
        MvcResult budget = mockMvc.perform(jsonPost("/api/budgets", financeToken, map(
                        "projectId", project.id,
                        "totalAmount", 5000)))
                .andExpect(status().isOk())
                .andReturn();
        long budgetId = idOf(budget);

        mockMvc.perform(jsonPost("/api/budgets/" + budgetId + "/expenses", financeToken, map(
                        "category", "Travel",
                        "description", "Not allowed on draft",
                        "amount", 100)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Transactions require an active budget"));
    }
}
