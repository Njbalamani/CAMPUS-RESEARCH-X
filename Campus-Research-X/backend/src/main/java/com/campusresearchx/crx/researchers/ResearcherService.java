package com.campusresearchx.crx.researchers;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.departments.Department;
import com.campusresearchx.crx.departments.DepartmentRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ResearcherService {

    private final ResearcherRepository researcherRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public ResearcherService(ResearcherRepository researcherRepository, DepartmentRepository departmentRepository,
                             UserRepository userRepository, AuditService auditService) {
        this.researcherRepository = researcherRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<ResearcherDtos.Summary> search(String search, Long departmentId, ResearcherStatus status, Pageable pageable) {
        Specification<Researcher> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), value),
                        cb.like(cb.lower(root.get("lastName")), value),
                        cb.like(cb.lower(root.get("email")), value),
                        cb.like(cb.lower(root.get("employeeId")), value),
                        cb.like(cb.lower(root.get("specialization")), value)));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return researcherRepository.findAll(specification, pageable).map(ResearcherDtos::summary);
    }

    @Transactional(readOnly = true)
    public ResearcherDtos.Detail findById(Long id) {
        return ResearcherDtos.detail(getEntity(id));
    }

    @Transactional(readOnly = true)
    public ResearcherDtos.Detail findByUserEmail(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResearcherDtos.detail(researcherRepository.findByUserId(user.id)
                .orElseThrow(() -> new ResourceNotFoundException("Researcher profile not linked to this account")));
    }

    @Transactional
    public ResearcherDtos.Detail create(ResearcherDtos.Request request) {
        validateUnique(request, null);
        Researcher researcher = new Researcher();
        apply(researcher, request);
        Researcher saved = researcherRepository.save(researcher);
        auditService.log(AuditAction.CREATE, "Researcher", saved.id, "Registered researcher " + saved.employeeId);
        return ResearcherDtos.detail(saved);
    }

    @Transactional
    public ResearcherDtos.Detail update(Long id, ResearcherDtos.Request request) {
        Researcher researcher = getEntity(id);
        validateUnique(request, researcher);
        apply(researcher, request);
        auditService.log(AuditAction.UPDATE, "Researcher", id, "Updated researcher " + researcher.employeeId);
        return ResearcherDtos.detail(researcherRepository.save(researcher));
    }

    @Transactional
    public ResearcherDtos.QualificationView addQualification(Long id, ResearcherDtos.QualificationRequest request) {
        Researcher researcher = getEntity(id);
        ResearchQualification qualification = new ResearchQualification();
        qualification.researcher = researcher;
        qualification.degree = request.degree();
        qualification.institution = request.institution();
        qualification.fieldOfStudy = request.fieldOfStudy();
        qualification.startYear = request.startYear();
        qualification.endYear = request.endYear();
        qualification.grade = request.grade();
        researcher.qualifications.add(qualification);
        researcherRepository.save(researcher);
        auditService.log(AuditAction.CREATE, "ResearcherQualification", researcher.id, "Added qualification " + request.degree());
        return new ResearcherDtos.QualificationView(qualification.id, qualification.degree, qualification.institution,
                qualification.fieldOfStudy, qualification.startYear, qualification.endYear, qualification.grade);
    }

    @Transactional
    public ResearcherDtos.ExperienceView addExperience(Long id, ResearcherDtos.ExperienceRequest request) {
        Researcher researcher = getEntity(id);
        ResearchExperience experience = new ResearchExperience();
        experience.researcher = researcher;
        experience.employer = request.employer();
        experience.position = request.position();
        experience.startDate = request.startDate();
        experience.endDate = request.endDate();
        experience.description = request.description();
        researcher.experiences.add(experience);
        researcherRepository.save(researcher);
        auditService.log(AuditAction.CREATE, "ResearcherExperience", researcher.id, "Added research experience " + request.position());
        return new ResearcherDtos.ExperienceView(experience.id, experience.employer, experience.position,
                experience.startDate, experience.endDate, experience.description);
    }

    @Transactional
    public void delete(Long id) {
        Researcher researcher = getEntity(id);
        researcherRepository.delete(researcher);
        auditService.log(AuditAction.DELETE, "Researcher", id, "Deleted researcher " + researcher.employeeId);
    }

    public Researcher getEntity(Long id) {
        return researcherRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Researcher", id));
    }

    private void apply(Researcher researcher, ResearcherDtos.Request request) {
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.departmentId()));
        User user = null;
        if (request.userId() != null) {
            user = userRepository.findById(request.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.userId()));
            researcherRepository.findByUserId(user.id).ifPresent(existing -> {
                if (!existing.id.equals(researcher.id)) {
                    throw new BusinessRuleException("User account is already linked to another researcher");
                }
            });
        }
        researcher.employeeId = request.employeeId().toUpperCase();
        researcher.firstName = request.firstName();
        researcher.lastName = request.lastName();
        researcher.email = request.email().toLowerCase();
        researcher.phone = request.phone();
        researcher.designation = request.designation();
        researcher.specialization = request.specialization();
        researcher.orcidId = request.orcidId();
        researcher.highestQualification = request.highestQualification();
        researcher.researchExperienceYears = request.researchExperienceYears();
        researcher.bio = request.bio();
        researcher.joinedDate = request.joinedDate();
        researcher.status = request.status() == null ? ResearcherStatus.ACTIVE : request.status();
        researcher.department = department;
        researcher.user = user;
    }

    private void validateUnique(ResearcherDtos.Request request, Researcher current) {
        researcherRepository.findByEmailIgnoreCase(request.email()).ifPresent(existing -> {
            if (current == null || !existing.id.equals(current.id)) {
                throw new DuplicateResourceException("Researcher email already exists");
            }
        });
        if (researcherRepository.existsByEmployeeIdIgnoreCase(request.employeeId())
                && (current == null || !current.employeeId.equalsIgnoreCase(request.employeeId()))) {
            throw new DuplicateResourceException("Employee ID already exists");
        }
    }
}
