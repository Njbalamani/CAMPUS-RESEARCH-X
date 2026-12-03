package com.campusresearchx.crx.milestones;

import com.campusresearchx.crx.common.DomainEnums.MilestoneStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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

@RestController
@RequestMapping("/api/milestones")
public class MilestoneController {

    private final MilestoneService milestoneService;

    public MilestoneController(MilestoneService milestoneService) {
        this.milestoneService = milestoneService;
    }

    @GetMapping
    public Page<MilestoneDtos.View> search(@RequestParam(required = false) String search,
                                            @RequestParam(required = false) Long projectId,
                                            @RequestParam(required = false) MilestoneStatus status,
                                            @RequestParam(required = false) Boolean overdue,
                                            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return milestoneService.search(search, projectId, status, overdue, pageable);
    }

    @GetMapping("/overdue")
    public Page<MilestoneDtos.View> overdue(@PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return milestoneService.search(null, null, MilestoneStatus.OVERDUE, true, pageable);
    }

    @GetMapping("/projects/{projectId}/progress")
    public MilestoneDtos.ProgressView progress(@PathVariable Long projectId) {
        return milestoneService.progressReport(projectId);
    }

    @GetMapping("/{id}")
    public MilestoneDtos.View findById(@PathVariable Long id) {
        return milestoneService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public MilestoneDtos.View create(@Valid @RequestBody MilestoneDtos.Request request) {
        return milestoneService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public MilestoneDtos.View update(@PathVariable Long id, @Valid @RequestBody MilestoneDtos.Request request) {
        return milestoneService.update(id, request);
    }

    @PostMapping("/{id}/submit")
    public MilestoneDtos.View submit(@PathVariable Long id, @Valid @RequestBody MilestoneDtos.SubmitRequest request) {
        return milestoneService.submit(id, request);
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public MilestoneDtos.View review(@PathVariable Long id, @Valid @RequestBody MilestoneDtos.ReviewRequest request) {
        return milestoneService.review(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public void delete(@PathVariable Long id) {
        milestoneService.delete(id);
    }
}
