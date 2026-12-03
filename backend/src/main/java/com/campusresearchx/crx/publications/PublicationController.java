package com.campusresearchx.crx.publications;

import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationType;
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
@RequestMapping("/api/publications")
public class PublicationController {

    private final PublicationService publicationService;

    public PublicationController(PublicationService publicationService) {
        this.publicationService = publicationService;
    }

    @GetMapping
    public Page<PublicationDtos.Summary> search(@RequestParam(required = false) String search,
                                                 @RequestParam(required = false) PublicationStatus status,
                                                 @RequestParam(required = false) PublicationType type,
                                                 @RequestParam(required = false) Long projectId,
                                                 @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return publicationService.search(search, status, type, projectId, pageable);
    }

    @GetMapping("/{id}")
    public PublicationDtos.Detail findById(@PathVariable Long id) {
        return publicationService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PublicationDtos.Detail create(@Valid @RequestBody PublicationDtos.Request request) {
        return publicationService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PublicationDtos.Detail update(@PathVariable Long id, @Valid @RequestBody PublicationDtos.Request request) {
        return publicationService.update(id, request);
    }

    @PostMapping("/{id}/authors")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PublicationDtos.AuthorView addAuthor(@PathVariable Long id, @Valid @RequestBody PublicationDtos.AuthorRequest request) {
        return publicationService.addAuthor(id, request);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PublicationDtos.Detail submit(@PathVariable Long id) {
        return publicationService.submit(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public PublicationDtos.Detail approve(@PathVariable Long id, @Valid @RequestBody PublicationDtos.DecisionRequest request) {
        return publicationService.decide(id, request);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public PublicationDtos.Detail publish(@PathVariable Long id) {
        return publicationService.publish(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        publicationService.delete(id);
    }
}
