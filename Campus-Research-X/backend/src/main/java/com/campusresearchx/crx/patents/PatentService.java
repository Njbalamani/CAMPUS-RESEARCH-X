package com.campusresearchx.crx.patents;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.InnovationStatus;
import com.campusresearchx.crx.common.DomainEnums.PatentStatus;
import com.campusresearchx.crx.common.DomainEnums.ResearcherStatus;
import com.campusresearchx.crx.common.DuplicateResourceException;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.projects.ResearchProject;
import com.campusresearchx.crx.projects.ResearchProjectRepository;
import com.campusresearchx.crx.researchers.Researcher;
import com.campusresearchx.crx.researchers.ResearcherRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class PatentService {

    private final InnovationRepository innovationRepository;
    private final PatentRepository patentRepository;
    private final ResearchProjectRepository projectRepository;
    private final ResearcherRepository researcherRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public PatentService(InnovationRepository innovationRepository, PatentRepository patentRepository,
                         ResearchProjectRepository projectRepository, ResearcherRepository researcherRepository,
                         UserRepository userRepository, AuditService auditService) {
        this.innovationRepository = innovationRepository;
        this.patentRepository = patentRepository;
        this.projectRepository = projectRepository;
        this.researcherRepository = researcherRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<PatentDtos.InnovationView> searchInnovations(String search, InnovationStatus status, Pageable pageable) {
        Specification<Innovation> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("category")), value),
                        cb.like(cb.lower(root.get("description")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return innovationRepository.findAll(specification, pageable).map(this::innovationView);
    }

    @Transactional(readOnly = true)
    public PatentDtos.InnovationView findInnovation(Long id) {
        return innovationView(getInnovation(id));
    }

    @Transactional
    public PatentDtos.InnovationView createInnovation(PatentDtos.InnovationRequest request) {
        Innovation innovation = new Innovation();
        apply(innovation, request);
        innovation.createdBy = currentUserOrNull();
        Innovation saved = innovationRepository.save(innovation);
        auditService.log(AuditAction.CREATE, "Innovation", saved.id, "Registered innovation " + saved.title);
        return innovationView(saved);
    }

    @Transactional
    public PatentDtos.InnovationView updateInnovation(Long id, PatentDtos.InnovationRequest request) {
        Innovation innovation = getInnovation(id);
        apply(innovation, request);
        auditService.log(AuditAction.UPDATE, "Innovation", id, "Updated innovation " + innovation.title);
        return innovationView(innovationRepository.save(innovation));
    }

    @Transactional
    public void deleteInnovation(Long id) {
        Innovation innovation = getInnovation(id);
        if (!innovation.patents.isEmpty()) {
            throw new BusinessRuleException("Innovation cannot be deleted while patents are linked");
        }
        innovationRepository.delete(innovation);
        auditService.log(AuditAction.DELETE, "Innovation", id, "Deleted innovation " + innovation.title);
    }

    @Transactional(readOnly = true)
    public Page<PatentDtos.PatentView> searchPatents(String search, PatentStatus status, Long innovationId, Pageable pageable) {
        Specification<Patent> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("applicationNumber")), value),
                        cb.like(cb.lower(root.get("jurisdiction")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (innovationId != null) {
                predicates.add(cb.equal(root.get("innovation").get("id"), innovationId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return patentRepository.findAll(specification, pageable).map(patent -> patentView(patent, 90));
    }

    @Transactional(readOnly = true)
    public PatentDtos.PatentView findPatent(Long id) {
        return patentView(getPatent(id), 90);
    }

    @Transactional
    public PatentDtos.PatentView createPatent(PatentDtos.PatentRequest request) {
        validatePatentRequest(request, null);
        Innovation innovation = getInnovation(request.innovationId());
        Patent patent = new Patent();
        patent.innovation = innovation;
        apply(patent, request);
        Patent saved = patentRepository.save(patent);
        auditService.log(AuditAction.CREATE, "Patent", saved.id, "Created patent application " + saved.applicationNumber);
        return patentView(saved, 90);
    }

    @Transactional
    public PatentDtos.PatentView updatePatent(Long id, PatentDtos.PatentRequest request) {
        Patent patent = getPatent(id);
        validatePatentRequest(request, patent);
        patent.innovation = getInnovation(request.innovationId());
        apply(patent, request);
        auditService.log(AuditAction.UPDATE, "Patent", id, "Updated patent " + patent.applicationNumber);
        return patentView(patentRepository.save(patent), 90);
    }

    @Transactional
    public PatentDtos.PatentView addInventor(Long id, PatentDtos.InventorRequest request) {
        Patent patent = getPatent(id);
        boolean duplicate = patent.inventors.stream().anyMatch(i -> i.researcher.id.equals(request.researcherId()));
        if (duplicate) {
            throw new DuplicateResourceException("Researcher is already listed as an inventor");
        }
        Researcher researcher = researcherRepository.findById(request.researcherId())
                .orElseThrow(() -> new ResourceNotFoundException("Researcher", request.researcherId()));
        if (researcher.status != ResearcherStatus.ACTIVE) {
            throw new BusinessRuleException("Only active researchers can be listed as inventors");
        }
        PatentInventor inventor = new PatentInventor();
        inventor.patent = patent;
        inventor.researcher = researcher;
        inventor.inventorOrder = request.inventorOrder() == null ? patent.inventors.size() + 1 : request.inventorOrder();
        inventor.contribution = request.contribution();
        patent.inventors.add(inventor);
        patentRepository.save(patent);
        auditService.log(AuditAction.ASSIGN, "PatentInventor", inventor.id, "Added inventor to patent " + patent.applicationNumber);
        return patentView(patent, 90);
    }

    @Transactional
    public PatentDtos.PatentView changeStatus(Long id, PatentStatus status) {
        Patent patent = getPatent(id);
        PatentStatus previous = patent.status;
        patent.status = status;
        auditService.log(AuditAction.UPDATE, "Patent", id, "Changed patent status from " + previous + " to " + status);
        return patentView(patentRepository.save(patent), 90);
    }

    @Transactional(readOnly = true)
    public List<PatentDtos.PatentView> expiring(int days) {
        LocalDate today = LocalDate.now();
        return patentRepository.findByExpiryDateBetweenAndStatusNotIn(today, today.plusDays(days),
                        List.of(PatentStatus.EXPIRED, PatentStatus.REJECTED))
                .stream().map(patent -> patentView(patent, days)).toList();
    }

    @Transactional
    public void deletePatent(Long id) {
        Patent patent = getPatent(id);
        if (patent.status != PatentStatus.DRAFT) {
            throw new BusinessRuleException("Only draft patents can be deleted");
        }
        patentRepository.delete(patent);
        auditService.log(AuditAction.DELETE, "Patent", id, "Deleted patent " + patent.applicationNumber);
    }

    private void apply(Innovation innovation, PatentDtos.InnovationRequest request) {
        ResearchProject project = request.projectId() == null ? null : projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResourceNotFoundException("ResearchProject", request.projectId()));
        innovation.title = request.title();
        innovation.description = request.description();
        innovation.category = request.category();
        innovation.status = request.status() == null ? InnovationStatus.DISCOVERY : request.status();
        innovation.registrationDate = request.registrationDate() == null ? LocalDate.now() : request.registrationDate();
        innovation.project = project;
    }

    private void apply(Patent patent, PatentDtos.PatentRequest request) {
        patent.applicationNumber = request.applicationNumber().toUpperCase();
        patent.title = request.title();
        patent.abstractText = request.abstractText();
        patent.jurisdiction = request.jurisdiction();
        patent.patentOffice = request.patentOffice();
        patent.filingDate = request.filingDate();
        patent.grantDate = request.grantDate();
        patent.expiryDate = request.expiryDate();
        patent.status = request.status() == null ? PatentStatus.DRAFT : request.status();
    }

    private void validatePatentRequest(PatentDtos.PatentRequest request, Patent current) {
        if (patentRepository.existsByApplicationNumberIgnoreCase(request.applicationNumber())
                && (current == null || !current.applicationNumber.equalsIgnoreCase(request.applicationNumber()))) {
            throw new DuplicateResourceException("Patent application number already exists");
        }
        if (request.expiryDate() != null && request.filingDate() != null && request.expiryDate().isBefore(request.filingDate())) {
            throw new BusinessRuleException("Patent expiry date cannot be before filing date");
        }
    }

    private Innovation getInnovation(Long id) {
        return innovationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Innovation", id));
    }

    private Patent getPatent(Long id) {
        return patentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Patent", id));
    }

    private User currentUserOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private PatentDtos.InnovationView innovationView(Innovation innovation) {
        return new PatentDtos.InnovationView(innovation.id, innovation.title, innovation.description, innovation.category,
                innovation.status, innovation.registrationDate, innovation.project == null ? null : innovation.project.id,
                innovation.project == null ? null : innovation.project.title, innovation.patents.size());
    }

    private PatentDtos.PatentView patentView(Patent patent, int lookaheadDays) {
        List<PatentDtos.InventorView> inventors = patent.inventors.stream()
                .sorted((a, b) -> a.inventorOrder.compareTo(b.inventorOrder))
                .map(i -> new PatentDtos.InventorView(i.id, i.researcher.id,
                        i.researcher.firstName + " " + i.researcher.lastName, i.inventorOrder, i.contribution))
                .toList();
        boolean expiring = patent.expiryDate != null && !patent.expiryDate.isBefore(LocalDate.now())
                && !patent.expiryDate.isAfter(LocalDate.now().plusDays(lookaheadDays));
        return new PatentDtos.PatentView(patent.id, patent.innovation.id, patent.innovation.title,
                patent.applicationNumber, patent.title, patent.abstractText, patent.jurisdiction, patent.patentOffice,
                patent.filingDate, patent.grantDate, patent.expiryDate, patent.status, inventors, expiring);
    }
}
