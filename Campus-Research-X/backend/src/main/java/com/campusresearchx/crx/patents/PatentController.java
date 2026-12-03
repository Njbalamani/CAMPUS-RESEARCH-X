package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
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

import java.util.List;

@RestController
@RequestMapping("/api/patents")
public class PatentController {

    private final PatentService patentService;

    public PatentController(PatentService patentService) {
        this.patentService = patentService;
    }

    @GetMapping
    public Page<PatentDtos.PatentView> search(@RequestParam(required = false) String search,
                                               @RequestParam(required = false) PatentStatus status,
                                               @RequestParam(required = false) Long innovationId,
                                               @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return patentService.searchPatents(search, status, innovationId, pageable);
    }

    @GetMapping("/expiring")
    public List<PatentDtos.PatentView> expiring(@RequestParam(defaultValue = "90") int days) {
        return patentService.expiring(days);
    }

    @GetMapping("/{id}")
    public PatentDtos.PatentView findById(@PathVariable Long id) {
        return patentService.findPatent(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PatentDtos.PatentView create(@Valid @RequestBody PatentDtos.PatentRequest request) {
        return patentService.createPatent(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PatentDtos.PatentView update(@PathVariable Long id, @Valid @RequestBody PatentDtos.PatentRequest request) {
        return patentService.updatePatent(id, request);
    }

    @PostMapping("/{id}/inventors")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR','PRINCIPAL_INVESTIGATOR','FACULTY_RESEARCHER')")
    public PatentDtos.PatentView addInventor(@PathVariable Long id, @Valid @RequestBody PatentDtos.InventorRequest request) {
        return patentService.addInventor(id, request);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public PatentDtos.PatentView changeStatus(@PathVariable Long id, @Valid @RequestBody PatentDtos.StatusRequest request) {
        return patentService.changeStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        patentService.deletePatent(id);
    }
}
