package com.campusresearchx.crx.projects;

import com.campusresearchx.crx.common.CsvWriter;
import com.campusresearchx.crx.common.DomainEnums.ProjectCategory;
import com.campusresearchx.crx.common.DomainEnums.ProjectStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Projects", description = "Research project lifecycle and reporting")
public class ProjectController {

    private static final List<String> EXPORT_HEADER = List.of(
            "id", "title", "status", "category", "department", "lead researcher",
            "budget", "start date", "end date", "progress");

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public Page<ProjectDtos.Summary> search(@RequestParam(required = false) String search,
                                            @RequestParam(required = false) ProjectStatus status,
                                            @RequestParam(required = false) ProjectCategory category,
                                            @RequestParam(required = false) Long departmentId,
                                            @RequestParam(required = false) Long researcherId,
                                            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return projectService.search(search, status, category, departmentId, researcherId, pageable);
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','FINANCE_OFFICER')")
    @Operation(summary = "Export research projects as CSV", description = "Exports all projects matching the optional search filters.")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String search,
                                         @RequestParam(required = false) ProjectStatus status,
                                         @RequestParam(required = false) ProjectCategory category,
                                         @RequestParam(required = false) Long departmentId,
                                         @RequestParam(required = false) Long researcherId) {
        List<List<String>> rows = projectService.export(search, status, category, departmentId, researcherId).stream()
                .map(project -> Arrays.asList(
                        String.valueOf(project.id()),
                        project.title(),
                        project.status().name(),
                        project.category().name(),
                        project.department(),
                        project.leadResearcher(),
                        project.budget() == null ? "" : project.budget().toPlainString(),
                        project.startDate() == null ? "" : project.startDate().toString(),
                        project.endDate() == null ? "" : project.endDate().toString(),
                        String.valueOf(project.progress())))
                .toList();
        return CsvWriter.response("projects.csv", CsvWriter.write(EXPORT_HEADER, rows));
    }

    @GetMapping("/researcher/{researcherId}")
    public Page<ProjectDtos.ParticipationView> participationHistory(@PathVariable Long researcherId,
                                                                     @PageableDefault(size = 20) Pageable pageable) {
        return projectService.participationHistory(researcherId, pageable);
    }

    @GetMapping("/{id}")
    public ProjectDtos.Detail findById(@PathVariable Long id) {
        return projectService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','FACULTY_RESEARCHER','PRINCIPAL_INVESTIGATOR')")
    public ProjectDtos.Detail create(@Valid @RequestBody ProjectDtos.Request request) {
        return projectService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','FACULTY_RESEARCHER','PRINCIPAL_INVESTIGATOR')")
    public ProjectDtos.Detail update(@PathVariable Long id, @Valid @RequestBody ProjectDtos.Request request) {
        return projectService.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public ProjectDtos.Detail submit(@PathVariable Long id) {
        return projectService.submit(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public ProjectDtos.Detail approve(@PathVariable Long id, @RequestBody ProjectDtos.DecisionRequest request) {
        return projectService.decide(id, request.approved(), request.comments());
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public ProjectDtos.Detail complete(@PathVariable Long id) {
        return projectService.complete(id);
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public ProjectDtos.MemberView addMember(@PathVariable Long id, @Valid @RequestBody ProjectDtos.MemberRequest request) {
        return projectService.addMember(id, request);
    }

    @DeleteMapping("/{projectId}/members/{memberId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR')")
    public void removeMember(@PathVariable Long projectId, @PathVariable Long memberId) {
        projectService.removeMember(projectId, memberId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }
}
