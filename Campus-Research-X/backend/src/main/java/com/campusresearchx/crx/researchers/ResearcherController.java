package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/api/researchers")
public class ResearcherController {

    private final ResearcherService researcherService;

    public ResearcherController(ResearcherService researcherService) {
        this.researcherService = researcherService;
    }

    @GetMapping
    public Page<ResearcherDtos.Summary> search(@RequestParam(required = false) String search,
                                               @RequestParam(required = false) Long departmentId,
                                               @RequestParam(required = false) ResearcherStatus status,
                                               @PageableDefault(size = 20, sort = "lastName") Pageable pageable) {
        return researcherService.search(search, departmentId, status, pageable);
    }

    @GetMapping("/me")
    public ResearcherDtos.Detail me(Authentication authentication) {
        return researcherService.findByUserEmail(authentication.getName());
    }

    @GetMapping("/{id}")
    public ResearcherDtos.Detail findById(@PathVariable Long id) {
        return researcherService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public ResearcherDtos.Detail create(@Valid @RequestBody ResearcherDtos.Request request) {
        return researcherService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public ResearcherDtos.Detail update(@PathVariable Long id, @Valid @RequestBody ResearcherDtos.Request request) {
        return researcherService.update(id, request);
    }

    @PostMapping("/{id}/qualifications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public ResearcherDtos.QualificationView addQualification(@PathVariable Long id,
                                                              @Valid @RequestBody ResearcherDtos.QualificationRequest request) {
        return researcherService.addQualification(id, request);
    }

    @PostMapping("/{id}/experiences")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public ResearcherDtos.ExperienceView addExperience(@PathVariable Long id,
                                                        @Valid @RequestBody ResearcherDtos.ExperienceRequest request) {
        return researcherService.addExperience(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        researcherService.delete(id);
    }
}
