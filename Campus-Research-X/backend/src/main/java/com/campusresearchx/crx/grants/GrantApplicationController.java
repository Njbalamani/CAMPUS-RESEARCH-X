package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.CsvWriter;
import com.campusresearchx.crx.common.DomainEnums.ApplicationStatus;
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
@RequestMapping("/api/grant-applications")
@Tag(name = "Grant Applications", description = "Grant application submission, evaluation and reporting")
public class GrantApplicationController {

    private static final List<String> EXPORT_HEADER = List.of(
            "id", "code", "title", "status", "project", "opportunity", "requested amount",
            "approved amount", "submitted date", "evaluated date");

    private final GrantService grantService;
    private final GrantApplicationHistoryRepository historyRepository;

    public GrantApplicationController(GrantService grantService, GrantApplicationHistoryRepository historyRepository) {
        this.grantService = grantService;
        this.historyRepository = historyRepository;
    }

    @GetMapping
    public Page<GrantDtos.ApplicationSummary> search(@RequestParam(required = false) String search,
                                                      @RequestParam(required = false) ApplicationStatus status,
                                                      @RequestParam(required = false) Long projectId,
                                                      @RequestParam(required = false) Long opportunityId,
                                                      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return grantService.searchApplications(search, status, projectId, opportunityId, pageable);
    }

    @GetMapping("/export")
    @Operation(summary = "Export grant applications as CSV")
    public ResponseEntity<byte[]> export() {
        List<List<String>> rows = grantService.exportApplications().stream()
                .map(application -> Arrays.asList(
                        String.valueOf(application.id()),
                        application.code(),
                        application.title(),
                        application.status().name(),
                        application.projectTitle(),
                        application.opportunityTitle(),
                        application.requestedAmount() == null ? "" : application.requestedAmount().toPlainString(),
                        application.approvedAmount() == null ? "" : application.approvedAmount().toPlainString(),
                        application.submittedAt() == null ? "" : application.submittedAt().toString(),
                        application.evaluatedAt() == null ? "" : application.evaluatedAt().toString()))
                .toList();
        return CsvWriter.response("grant-applications.csv", CsvWriter.write(EXPORT_HEADER, rows));
    }

    @GetMapping("/{id}")
    public GrantDtos.ApplicationDetail findById(@PathVariable Long id) {
        return grantService.findApplication(id);
    }

    @GetMapping("/{id}/history")
    public List<GrantDtos.HistoryView> history(@PathVariable Long id) {
        return historyRepository.findByApplicationIdOrderByOccurredAtDesc(id).stream()
                .map(h -> new GrantDtos.HistoryView(h.id, h.fromStatus, h.toStatus, h.action,
                        h.actor == null ? "system" : h.actor.email, h.comments, h.occurredAt))
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public GrantDtos.ApplicationDetail create(@Valid @RequestBody GrantDtos.ApplicationRequest request) {
        return grantService.createApplication(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public GrantDtos.ApplicationDetail update(@PathVariable Long id, @Valid @RequestBody GrantDtos.ApplicationRequest request) {
        return grantService.updateApplication(id, request);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public GrantDtos.ApplicationDetail submit(@PathVariable Long id) {
        return grantService.submitApplication(id);
    }

    @PostMapping("/{id}/evaluate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','FINANCE_OFFICER')")
    public GrantDtos.ApplicationDetail evaluate(@PathVariable Long id, @Valid @RequestBody GrantDtos.EvaluateRequest request) {
        return grantService.evaluateApplication(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        grantService.deleteApplication(id);
    }
}
