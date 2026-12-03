package com.campusresearchx.crx.departments;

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
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public Page<DepartmentDtos.Summary> search(@RequestParam(required = false) String search,
                                                @RequestParam(required = false) Boolean active,
                                                @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return departmentService.search(search, active, pageable);
    }

    @GetMapping("/{id}")
    public DepartmentDtos.Summary findById(@PathVariable Long id) {
        return departmentService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public DepartmentDtos.Summary create(@Valid @RequestBody DepartmentDtos.Request request) {
        return departmentService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public DepartmentDtos.Summary update(@PathVariable Long id, @Valid @RequestBody DepartmentDtos.Request request) {
        return departmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public void delete(@PathVariable Long id) {
        departmentService.delete(id);
    }
}
