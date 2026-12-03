package com.campusresearchx.crx.grants;

import com.campusresearchx.crx.common.DomainEnums.OpportunityStatus;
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
@RequestMapping("/api/grant-opportunities")
public class GrantOpportunityController {

    private final GrantService grantService;

    public GrantOpportunityController(GrantService grantService) {
        this.grantService = grantService;
    }

    @GetMapping
    public Page<GrantDtos.OpportunitySummary> search(@RequestParam(required = false) String search,
                                                      @RequestParam(required = false) OpportunityStatus status,
                                                      @PageableDefault(size = 20, sort = "deadline") Pageable pageable) {
        return grantService.searchOpportunities(search, status, pageable);
    }

    @GetMapping("/{id}")
    public GrantDtos.OpportunitySummary findById(@PathVariable Long id) {
        return grantService.findOpportunity(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public GrantDtos.OpportunitySummary create(@Valid @RequestBody GrantDtos.OpportunityRequest request) {
        return grantService.createOpportunity(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public GrantDtos.OpportunitySummary update(@PathVariable Long id, @Valid @RequestBody GrantDtos.OpportunityRequest request) {
        return grantService.updateOpportunity(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        grantService.deleteOpportunity(id);
    }
}
