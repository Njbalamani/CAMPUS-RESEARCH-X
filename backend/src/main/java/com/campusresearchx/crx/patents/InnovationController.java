package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.DomainEnums.InnovationStatus;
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
@RequestMapping("/api/innovations")
public class InnovationController {

    private final PatentService patentService;

    public InnovationController(PatentService patentService) {
        this.patentService = patentService;
    }

    @GetMapping
    public Page<PatentDtos.InnovationView> search(@RequestParam(required = false) String search,
                                                   @RequestParam(required = false) InnovationStatus status,
                                                   @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return patentService.searchInnovations(search, status, pageable);
    }

    @GetMapping("/{id}")
    public PatentDtos.InnovationView findById(@PathVariable Long id) {
        return patentService.findInnovation(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PatentDtos.InnovationView create(@Valid @RequestBody PatentDtos.InnovationRequest request) {
        return patentService.createInnovation(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PatentDtos.InnovationView update(@PathVariable Long id, @Valid @RequestBody PatentDtos.InnovationRequest request) {
        return patentService.updateInnovation(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        patentService.deleteInnovation(id);
    }
}
