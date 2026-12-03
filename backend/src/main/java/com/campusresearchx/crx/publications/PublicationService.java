package com.campusresearchx.crx.publications;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationType;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class PublicationService {

    private final PublicationRepository publicationRepository;
    private final PublicationHistoryRepository historyRepository;
    private final ResearchProjectRepository projectRepository;
    private final ResearcherRepository researcherRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public PublicationService(PublicationRepository publicationRepository, PublicationHistoryRepository historyRepository,
                              ResearchProjectRepository projectRepository, ResearcherRepository researcherRepository,
                              UserRepository userRepository, AuditService auditService) {
        this.publicationRepository = publicationRepository;
        this.historyRepository = historyRepository;
        this.projectRepository = projectRepository;
        this.researcherRepository = researcherRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<PublicationDtos.Summary> search(String search, PublicationStatus status, PublicationType type,
                                                Long projectId, Pageable pageable) {
        Specification<Publication> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), value),
                        cb.like(cb.lower(root.get("doi")), value),
                        cb.like(cb.lower(root.get("journalName")), value),
                        cb.like(cb.lower(root.get("conferenceName")), value)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return publicationRepository.findAll(specification, pageable).map(this::summary);
    }

    @Transactional(readOnly = true)
    public PublicationDtos.Detail findById(Long id) {
        return detail(getEntity(id));
    }

    @Transactional
    public PublicationDtos.Detail create(PublicationDtos.Request request) {
        validateDoi(request.doi(), null);
        Publication publication = new Publication();
        apply(publication, request);
        publication.status = PublicationStatus.DRAFT;
        publication.submittedBy = currentUserOrNull();
        addHistory(publication, null, PublicationStatus.DRAFT, "CREATED", "Publication registered");
        Publication saved = publicationRepository.save(publication);
        auditService.log(AuditAction.CREATE, "Publication", saved.id, "Registered publication " + saved.title);
        return detail(saved);
    }

    @Transactional
    public PublicationDtos.Detail update(Long id, PublicationDtos.Request request) {
        Publication publication = getEntity(id);
        if (publication.status == PublicationStatus.PUBLISHED || publication.status == PublicationStatus.APPROVED) {
            throw new BusinessRuleException("Approved or published publications cannot be edited");
        }
        validateDoi(request.doi(), publication);
        apply(publication, request);
        auditService.log(AuditAction.UPDATE, "Publication", id, "Updated publication " + publication.title);
        return detail(publicationRepository.save(publication));
    }

    @Transactional
    public PublicationDtos.AuthorView addAuthor(Long id, PublicationDtos.AuthorRequest request) {
        Publication publication = getEntity(id);
        if (publication.status == PublicationStatus.PUBLISHED) {
            throw new BusinessRuleException("Published publications cannot be modified");
        }
        boolean duplicate = publication.authors.stream().anyMatch(a -> a.researcher.id.equals(request.researcherId()));
        if (duplicate) {
            throw new DuplicateResourceException("Researcher is already an author of this publication");
        }
        Researcher researcher = researcherRepository.findById(request.researcherId())
                .orElseThrow(() -> new ResourceNotFoundException("Researcher", request.researcherId()));
        if (researcher.status != ResearcherStatus.ACTIVE) {
            throw new BusinessRuleException("Only active researchers can be added as authors");
        }
        if (request.correspondingAuthor()) {
            publication.authors.forEach(a -> a.correspondingAuthor = false);
        }
        PublicationAuthor author = new PublicationAuthor();
        author.publication = publication;
        author.researcher = researcher;
        author.authorOrder = request.authorOrder() == null ? publication.authors.size() + 1 : request.authorOrder();
        author.correspondingAuthor = request.correspondingAuthor();
        publication.authors.add(author);
        publicationRepository.save(publication);
        auditService.log(AuditAction.ASSIGN, "PublicationAuthor", author.id, "Added author to publication " + publication.title);
        return new PublicationDtos.AuthorView(author.id, researcher.id, researcher.firstName + " " + researcher.lastName,
                author.authorOrder, author.correspondingAuthor);
    }

    @Transactional
    public PublicationDtos.Detail submit(Long id) {
        Publication publication = getEntity(id);
        if (publication.status != PublicationStatus.DRAFT && publication.status != PublicationStatus.REJECTED) {
            throw new BusinessRuleException("Only draft or rejected publications can be submitted");
        }
        if (publication.authors.isEmpty()) {
            throw new BusinessRuleException("A publication must have at least one author");
        }
        PublicationStatus previous = publication.status;
        publication.status = PublicationStatus.SUBMITTED;
        publication.submittedAt = Instant.now();
        addHistory(publication, previous, PublicationStatus.SUBMITTED, "SUBMITTED", "Submitted for approval");
        auditService.log(AuditAction.SUBMIT, "Publication", id, "Submitted publication " + publication.title);
        return detail(publicationRepository.save(publication));
    }

    @Transactional
    public PublicationDtos.Detail decide(Long id, PublicationDtos.DecisionRequest request) {
        Publication publication = getEntity(id);
        if (publication.status != PublicationStatus.SUBMITTED && publication.status != PublicationStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("Only submitted publications can be reviewed");
        }
        PublicationStatus previous = publication.status;
        publication.status = request.approved() ? PublicationStatus.APPROVED : PublicationStatus.REJECTED;
        publication.approvedBy = currentUser();
        publication.approvedAt = Instant.now();
        if (request.publicationDate() != null) {
            publication.publicationDate = request.publicationDate();
        }
        addHistory(publication, previous, publication.status, request.approved() ? "APPROVED" : "REJECTED", request.comments());
        auditService.log(request.approved() ? AuditAction.APPROVE : AuditAction.REJECT, "Publication", id,
                (request.approved() ? "Approved" : "Rejected") + " publication " + publication.title);
        return detail(publicationRepository.save(publication));
    }

    @Transactional
    public PublicationDtos.Detail publish(Long id) {
        Publication publication = getEntity(id);
        if (publication.status != PublicationStatus.APPROVED) {
            throw new BusinessRuleException("Only approved publications can be published");
        }
        PublicationStatus previous = publication.status;
        publication.status = PublicationStatus.PUBLISHED;
        if (publication.publicationDate == null) {
            publication.publicationDate = LocalDate.now();
        }
        addHistory(publication, previous, PublicationStatus.PUBLISHED, "PUBLISHED", "Publication published");
        auditService.log(AuditAction.UPDATE, "Publication", id, "Published publication " + publication.title);
        return detail(publicationRepository.save(publication));
    }

    @Transactional
    public void delete(Long id) {
        Publication publication = getEntity(id);
        if (publication.status != PublicationStatus.DRAFT && publication.status != PublicationStatus.REJECTED) {
            throw new BusinessRuleException("Only draft or rejected publications can be deleted");
        }
        publicationRepository.delete(publication);
        auditService.log(AuditAction.DELETE, "Publication", id, "Deleted publication " + publication.title);
    }

    public Publication getEntity(Long id) {
        return publicationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Publication", id));
    }

    private void apply(Publication publication, PublicationDtos.Request request) {
        ResearchProject project = null;
        if (request.projectId() != null) {
            project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new ResourceNotFoundException("ResearchProject", request.projectId()));
        }
        publication.title = request.title();
        publication.abstractText = request.abstractText();
        publication.type = request.type();
        publication.journalName = request.journalName();
        publication.conferenceName = request.conferenceName();
        publication.volume = request.volume();
        publication.issue = request.issue();
        publication.pages = request.pages();
        publication.doi = request.doi();
        publication.url = request.url();
        publication.publicationDate = request.publicationDate();
        publication.project = project;
    }

    private void validateDoi(String doi, Publication current) {
        if (doi == null || doi.isBlank()) {
            return;
        }
        publicationRepository.findByDoiIgnoreCase(doi).ifPresent(existing -> {
            if (current == null || !existing.id.equals(current.id)) {
                throw new DuplicateResourceException("A publication with this DOI already exists");
            }
        });
    }

    private void addHistory(Publication publication, PublicationStatus from, PublicationStatus to, String action, String comments) {
        PublicationHistory history = new PublicationHistory();
        history.publication = publication;
        history.fromStatus = from;
        history.toStatus = to;
        history.action = action;
        history.comments = comments;
        history.actor = currentUserOrNull();
        history.occurredAt = Instant.now();
        publication.history.add(history);
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private User currentUserOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private PublicationDtos.Summary summary(Publication publication) {
        return new PublicationDtos.Summary(publication.id, publication.title, publication.type, publication.status,
                publication.journalName, publication.conferenceName, publication.doi, publication.publicationDate,
                publication.project == null ? null : publication.project.id,
                publication.project == null ? null : publication.project.title);
    }

    private PublicationDtos.Detail detail(Publication publication) {
        List<PublicationDtos.AuthorView> authors = publication.authors.stream()
                .sorted((a, b) -> a.authorOrder.compareTo(b.authorOrder))
                .map(a -> new PublicationDtos.AuthorView(a.id, a.researcher.id,
                        a.researcher.firstName + " " + a.researcher.lastName, a.authorOrder, a.correspondingAuthor))
                .toList();
        List<PublicationDtos.HistoryView> history = publication.history.stream()
                .sorted((a, b) -> b.occurredAt.compareTo(a.occurredAt))
                .map(h -> new PublicationDtos.HistoryView(h.id, h.fromStatus, h.toStatus, h.action,
                        h.actor == null ? "system" : h.actor.email, h.comments, h.occurredAt))
                .toList();
        return new PublicationDtos.Detail(publication.id, publication.title, publication.abstractText, publication.type,
                publication.journalName, publication.conferenceName, publication.volume, publication.issue, publication.pages,
                publication.doi, publication.url, publication.publicationDate, publication.status,
                publication.project == null ? null : publication.project.id,
                publication.project == null ? null : publication.project.title, authors, history);
    }
}
