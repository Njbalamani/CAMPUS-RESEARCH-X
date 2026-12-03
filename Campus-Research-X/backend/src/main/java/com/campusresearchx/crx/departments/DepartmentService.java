package com.campusresearchx.crx.departments;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.researchers.ResearcherRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final ResearcherRepository researcherRepository;
    private final AuditService auditService;

    public DepartmentService(DepartmentRepository departmentRepository, ResearcherRepository researcherRepository, AuditService auditService) {
        this.departmentRepository = departmentRepository;
        this.researcherRepository = researcherRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<DepartmentDtos.Summary> search(String search, Boolean active, Pageable pageable) {
        Specification<Department> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), value),
                        cb.like(cb.lower(root.get("code")), value),
                        cb.like(cb.lower(root.get("headOfDepartment")), value)));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return departmentRepository.findAll(specification, pageable).map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public DepartmentDtos.Summary findById(Long id) {
        return toSummary(getEntity(id));
    }

    @Transactional
    public DepartmentDtos.Summary create(DepartmentDtos.Request request) {
        if (departmentRepository.existsByCodeIgnoreCase(request.code())) {
            throw new DuplicateResourceException("Department code already exists");
        }
        Department department = new Department();
        apply(department, request);
        Department saved = departmentRepository.save(department);
        auditService.log(AuditAction.CREATE, "Department", saved.id, "Created department " + saved.code);
        return toSummary(saved);
    }

    @Transactional
    public DepartmentDtos.Summary update(Long id, DepartmentDtos.Request request) {
        Department department = getEntity(id);
        if (!department.code.equalsIgnoreCase(request.code()) && departmentRepository.existsByCodeIgnoreCase(request.code())) {
            throw new DuplicateResourceException("Department code already exists");
        }
        apply(department, request);
        auditService.log(AuditAction.UPDATE, "Department", id, "Updated department " + department.code);
        return toSummary(departmentRepository.save(department));
    }

    @Transactional
    public void delete(Long id) {
        Department department = getEntity(id);
        if (researcherRepository.countByDepartmentId(id) > 0) {
            throw new com.campusresearchx.crx.common.BusinessRuleException("Department cannot be deleted while researchers are assigned");
        }
        departmentRepository.delete(department);
        auditService.log(AuditAction.DELETE, "Department", id, "Deleted department " + department.code);
    }

    public Department getEntity(Long id) {
        return departmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department", id));
    }

    private void apply(Department department, DepartmentDtos.Request request) {
        department.name = request.name();
        department.code = request.code().toUpperCase();
        department.description = request.description();
        department.email = request.email();
        department.phone = request.phone();
        department.headOfDepartment = request.headOfDepartment();
        department.active = request.active();
    }

    private DepartmentDtos.Summary toSummary(Department department) {
        return new DepartmentDtos.Summary(department.id, department.name, department.code, department.description,
                department.email, department.phone, department.headOfDepartment, department.active,
                researcherRepository.countByDepartmentId(department.id));
    }
}
