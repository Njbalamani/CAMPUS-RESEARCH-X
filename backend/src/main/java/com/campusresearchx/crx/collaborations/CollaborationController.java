package com.campusresearchx.crx.collaborations;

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
@RequestMapping("/api/collaborations/groups")
public class CollaborationController {

    private final CollaborationService collaborationService;

    public CollaborationController(CollaborationService collaborationService) {
        this.collaborationService = collaborationService;
    }

    @GetMapping
    public Page<CollaborationDtos.GroupSummary> search(@RequestParam(required = false) String search,
                                                        @RequestParam(required = false) Long projectId,
                                                        @RequestParam(required = false) Boolean active,
                                                        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return collaborationService.search(search, projectId, active, pageable);
    }

    @GetMapping("/{id}")
    public CollaborationDtos.GroupDetail findById(@PathVariable Long id) {
        return collaborationService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER','EXTERNAL_RESEARCH_COLLABORATOR')")
    public CollaborationDtos.GroupDetail create(@Valid @RequestBody CollaborationDtos.GroupRequest request) {
        return collaborationService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public CollaborationDtos.GroupDetail update(@PathVariable Long id, @Valid @RequestBody CollaborationDtos.GroupRequest request) {
        return collaborationService.update(id, request);
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public CollaborationDtos.MemberView invite(@PathVariable Long id, @Valid @RequestBody CollaborationDtos.MemberRequest request) {
        return collaborationService.inviteMember(id, request);
    }

    @PostMapping("/{id}/members/{memberId}/accept")
    public CollaborationDtos.MemberView accept(@PathVariable Long id, @PathVariable Long memberId) {
        return collaborationService.acceptInvitation(id, memberId);
    }

    @DeleteMapping("/{id}/members/{memberId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public void removeMember(@PathVariable Long id, @PathVariable Long memberId) {
        collaborationService.removeMember(id, memberId);
    }

    @PostMapping("/{id}/activities")
    public CollaborationDtos.ActivityView addActivity(@PathVariable Long id,
                                                        @Valid @RequestBody CollaborationDtos.ActivityRequest request) {
        return collaborationService.addActivity(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        collaborationService.delete(id);
    }
}
