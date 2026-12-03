package com.campusresearchx.crx.analytics;

import java.math.BigDecimal;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record NameValue(String name, long value) {
    }

    public record DepartmentActivity(String name, long projects) {
    }

    public record PublicationStat(String name, long count) {
    }

    public record PatentStat(String name, long count) {
    }

    public record BudgetUtilization(String project, BigDecimal utilizationPercentage, BigDecimal remainingAmount) {
    }

    public record MonthlyTrend(String month, long projects, long grants) {
    }

    public record PerformanceRow(Long researcherId, String researcherName, long projects, long grants, long publications) {
    }

    public record Dashboard(long totalProjects, long activeProjects, long completedProjects, long pendingGrantApplications,
                            BigDecimal totalApprovedFunding, long publicationsCount, long patentsCount,
                            long activeResearchers, java.util.List<DepartmentActivity> departmentActivity,
                            java.util.List<PublicationStat> publicationStats, java.util.List<PatentStat> patentStats,
                            java.util.List<BudgetUtilization> budgetUtilization, java.util.List<MonthlyTrend> monthlyTrend) {
    }
}
