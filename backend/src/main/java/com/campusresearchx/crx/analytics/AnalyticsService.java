package com.campusresearchx.crx.analytics;

import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.funding.FundingService;
import com.campusresearchx.crx.grants.GrantApplication;
import com.campusresearchx.crx.grants.GrantApplicationRepository;
import com.campusresearchx.crx.patents.PatentRepository;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.publications.PublicationRepository;
import com.campusresearchx.crx.researchers.ResearcherRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class AnalyticsService {

    private final ResearchProjectRepository projectRepository;
    private final GrantApplicationRepository grantApplicationRepository;
    private final PublicationRepository publicationRepository;
    private final PatentRepository patentRepository;
    private final ResearcherRepository researcherRepository;
    private final FundingService fundingService;

    public AnalyticsService(ResearchProjectRepository projectRepository, GrantApplicationRepository grantApplicationRepository,
                            PublicationRepository publicationRepository, PatentRepository patentRepository,
                            ResearcherRepository researcherRepository, FundingService fundingService) {
        this.projectRepository = projectRepository;
        this.grantApplicationRepository = grantApplicationRepository;
        this.publicationRepository = publicationRepository;
        this.patentRepository = patentRepository;
        this.researcherRepository = researcherRepository;
        this.fundingService = fundingService;
    }

    @Cacheable("analytics-dashboard")
    @Transactional(readOnly = true)
    public AnalyticsDtos.Dashboard dashboard() {
        List<ResearchProject> projects = projectRepository.findAll();
        List<GrantApplication> applications = grantApplicationRepository.findAll();
        long active = projects.stream()
                .filter(p -> p.status == ProjectStatus.ACTIVE || p.status == ProjectStatus.APPROVED).count();
        long completed = projectRepository.countByStatus(ProjectStatus.COMPLETED);
        BigDecimal approvedFunding = grantApplicationRepository.sumApprovedAmountByStatus(ApplicationStatus.APPROVED);
        return new AnalyticsDtos.Dashboard(
                projects.size(),
                active,
                completed,
                grantApplicationRepository.countByStatus(ApplicationStatus.SUBMITTED)
                        + grantApplicationRepository.countByStatus(ApplicationStatus.UNDER_REVIEW),
                approvedFunding == null ? BigDecimal.ZERO : approvedFunding,
                publicationRepository.count(),
                patentRepository.count(),
                researcherRepository.countByStatus(ResearcherStatus.ACTIVE),
                departmentActivity(projects),
                publicationStats(),
                patentStats(),
                budgetUtilization(),
                monthlyTrend(projects, applications));
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.DepartmentActivity> departments() {
        return departmentActivity(projectRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.PublicationStat> publications() {
        return publicationStats();
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.PatentStat> patents() {
        return patentStats();
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.BudgetUtilization> budgetUtilization() {
        return fundingService.reports().stream()
                .map(report -> new AnalyticsDtos.BudgetUtilization(report.projectTitle(),
                        report.utilizationPercentage(), report.remainingAmount()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.PerformanceRow> performance() {
        List<ResearchProject> projects = projectRepository.findAll();
        List<GrantApplication> applications = grantApplicationRepository.findAll();
        Map<Long, Long> projectCounts = new LinkedHashMap<>();
        Map<Long, Long> grantCounts = new LinkedHashMap<>();
        Map<Long, Long> publicationCounts = new LinkedHashMap<>();
        projects.forEach(project -> projectCounts.merge(project.principalInvestigator.id, 1L, Long::sum));
        applications.forEach(application -> {
            Long researcherId = application.project.principalInvestigator.id;
            grantCounts.merge(researcherId, 1L, Long::sum);
        });
        publicationRepository.findAll().forEach(publication -> {
            if (publication.project != null) {
                publicationCounts.merge(publication.project.principalInvestigator.id, 1L, Long::sum);
            }
        });
        List<AnalyticsDtos.PerformanceRow> rows = new ArrayList<>();
        researcherRepository.findAll().forEach(researcher -> {
            Long id = researcher.id;
            long projectsCount = projectCounts.getOrDefault(id, 0L);
            long grantsCount = grantCounts.getOrDefault(id, 0L);
            long publicationsCount = publicationCounts.getOrDefault(id, 0L);
            if (projectsCount + grantsCount + publicationsCount > 0) {
                rows.add(new AnalyticsDtos.PerformanceRow(id, researcher.firstName + " " + researcher.lastName,
                        projectsCount, grantsCount, publicationsCount));
            }
        });
        return rows.stream().sorted(Comparator.comparingLong(AnalyticsDtos.PerformanceRow::projects).reversed()).toList();
    }

    private List<AnalyticsDtos.DepartmentActivity> departmentActivity(List<ResearchProject> projects) {
        Map<String, Long> counts = new TreeMap<>();
        projects.stream()
                .filter(project -> project.department != null && project.department.name != null)
                .forEach(project -> counts.merge(project.department.name, 1L, Long::sum));
        return counts.entrySet().stream()
                .map(entry -> new AnalyticsDtos.DepartmentActivity(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(AnalyticsDtos.DepartmentActivity::projects).reversed())
                .toList();
    }

    private List<AnalyticsDtos.PublicationStat> publicationStats() {
        Map<String, Long> counts = new TreeMap<>();
        publicationRepository.findAll().stream()
                .filter(publication -> publication.type != null)
                .forEach(publication -> counts.merge(publication.type.name(), 1L, Long::sum));
        return counts.entrySet().stream()
                .map(entry -> new AnalyticsDtos.PublicationStat(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<AnalyticsDtos.PatentStat> patentStats() {
        Map<String, Long> counts = new TreeMap<>();
        patentRepository.findAll().stream()
                .filter(patent -> patent.status != null)
                .forEach(patent -> counts.merge(patent.status.name(), 1L, Long::sum));
        return counts.entrySet().stream()
                .map(entry -> new AnalyticsDtos.PatentStat(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<AnalyticsDtos.MonthlyTrend> monthlyTrend(List<ResearchProject> projects, List<GrantApplication> applications) {
        Map<String, long[]> counts = new TreeMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
        projects.forEach(project -> {
            if (project.createdAt != null) {
                String month = LocalDateTime.ofInstant(project.createdAt, ZoneOffset.UTC).format(formatter);
                counts.computeIfAbsent(month, key -> new long[2])[0]++;
            }
        });
        applications.forEach(application -> {
            if (application.createdAt != null) {
                String month = LocalDateTime.ofInstant(application.createdAt, ZoneOffset.UTC).format(formatter);
                counts.computeIfAbsent(month, key -> new long[2])[1]++;
            }
        });
        return counts.entrySet().stream()
                .map(entry -> new AnalyticsDtos.MonthlyTrend(entry.getKey(), entry.getValue()[0], entry.getValue()[1]))
                .toList();
    }
}
