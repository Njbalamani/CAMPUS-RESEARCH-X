package com.campusresearchx.crx.analytics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public AnalyticsDtos.Dashboard dashboard() {
        return analyticsService.dashboard();
    }

    @GetMapping("/departments")
    public List<AnalyticsDtos.DepartmentActivity> departments() {
        return analyticsService.departments();
    }

    @GetMapping("/publications")
    public List<AnalyticsDtos.PublicationStat> publications() {
        return analyticsService.publications();
    }

    @GetMapping("/patents")
    public List<AnalyticsDtos.PatentStat> patents() {
        return analyticsService.patents();
    }

    @GetMapping("/budget-utilization")
    public List<AnalyticsDtos.BudgetUtilization> budgetUtilization() {
        return analyticsService.budgetUtilization();
    }

    @GetMapping("/performance")
    public List<AnalyticsDtos.PerformanceRow> performance() {
        return analyticsService.performance();
    }
}
