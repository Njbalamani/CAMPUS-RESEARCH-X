package com.campusresearchx.crx.documents;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AccessLevel;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.common.DomainEnums.DocumentCategory;
import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.ResourceNotFoundException;
import com.campusresearchx.crx.budgets.BudgetRepository;
import com.campusresearchx.crx.grants.GrantApplicationRepository;
import com.campusresearchx.crx.projects.ProjectMemberRepository;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentAuditRepository documentAuditRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository memberRepository;
    private final GrantApplicationRepository grantApplicationRepository;
    private final BudgetRepository budgetRepository;
    private final AuditService auditService;
    private final Path storagePath;

    public DocumentService(DocumentRepository documentRepository, DocumentAuditRepository documentAuditRepository,
                           UserRepository userRepository, ProjectMemberRepository memberRepository,
                           GrantApplicationRepository grantApplicationRepository, BudgetRepository budgetRepository,
                           AuditService auditService, @Value("${app.documents.storage-path}") String storagePath) {
        this.documentRepository = documentRepository;
        this.documentAuditRepository = documentAuditRepository;
        this.userRepository = userRepository;
        this.memberRepository = memberRepository;
        this.grantApplicationRepository = grantApplicationRepository;
        this.budgetRepository = budgetRepository;
        this.auditService = auditService;
        this.storagePath = Paths.get(storagePath).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public Page<DocumentDtos.View> search(String search, DocumentCategory category, String entityType, String entityId,
                                          AccessLevel accessLevel, Pageable pageable) {
        Specification<Document> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), value),
                        cb.like(cb.lower(root.get("originalFileName")), value)));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), entityType));
            }
            if (entityId != null && !entityId.isBlank()) {
                predicates.add(cb.equal(root.get("entityId"), entityId));
            }
            if (accessLevel != null) {
                predicates.add(cb.equal(root.get("accessLevel"), accessLevel));
            }
            predicates.add(cb.equal(root.get("active"), true));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<Document> page = documentRepository.findAll(specification, pageable);
        User user = currentUser();
        List<DocumentDtos.View> visible = page.getContent().stream()
                .filter(document -> canAccess(document, user))
                .map(DocumentDtos::from).toList();
        return new PageImpl<>(visible, pageable, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public DocumentDtos.View findById(UUID id) {
        Document document = getEntity(id);
        checkAccess(document, currentUser());
        return DocumentDtos.from(document);
    }

    @Transactional
    public DocumentDtos.View upload(MultipartFile file, DocumentCategory category, String entityType, String entityId,
                                     AccessLevel accessLevel, UUID versionOf) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Uploaded file is empty");
        }
        if (file.getSize() > 25L * 1024 * 1024) {
            throw new BusinessRuleException("File exceeds the 25 MB limit");
        }
        User user = currentUser();
        Document previous = versionOf == null ? null : getEntity(versionOf);
        if (previous != null && (!previous.entityType.equalsIgnoreCase(entityType) || !previous.entityId.equals(entityId))) {
            throw new BusinessRuleException("A new version must keep the same entity type and entity id");
        }
        try {
            Files.createDirectories(storagePath);
            byte[] bytes = file.getBytes();
            Document document = new Document();
            document.id = UUID.randomUUID();
            document.name = safeName(file.getOriginalFilename());
            document.originalFileName = file.getOriginalFilename();
            document.contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
            document.fileSize = file.getSize();
            document.storagePath = storagePath.resolve(document.id.toString()).toString();
            document.checksum = checksum(bytes);
            document.category = category;
            document.entityType = entityType;
            document.entityId = entityId;
            document.accessLevel = accessLevel == null ? AccessLevel.INTERNAL : accessLevel;
            document.versionGroupId = previous == null ? document.id : previous.versionGroupId;
            document.version = previous == null ? 1 : documentRepository.findByVersionGroupIdOrderByVersionDesc(previous.versionGroupId).stream()
                    .findFirst().map(d -> d.version + 1).orElse(2);
            document.uploadedBy = user;
            document.uploadedAt = Instant.now();
            document.active = true;
            Files.write(Paths.get(document.storagePath), bytes);
            if (previous != null) {
                previous.active = false;
                documentRepository.save(previous);
            }
            Document saved = documentRepository.save(document);
            recordAudit(saved, "UPLOAD", "Uploaded " + document.originalFileName + " version " + document.version, user);
            auditService.log(AuditAction.UPLOAD, "Document", saved.id, "Uploaded document " + document.originalFileName);
            return DocumentDtos.from(saved);
        } catch (IOException ex) {
            throw new BusinessRuleException("Unable to store uploaded file");
        }
    }

    @Transactional
    public Resource download(UUID id) {
        Document document = getEntity(id);
        checkAccess(document, currentUser());
        Path path = Paths.get(document.storagePath);
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("Stored file");
        }
        recordAudit(document, "DOWNLOAD", "Downloaded " + document.originalFileName, currentUser());
        auditService.log(AuditAction.DOWNLOAD, "Document", id, "Downloaded document " + document.originalFileName);
        return new FileSystemResource(path);
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.View> versions(UUID id) {
        Document document = getEntity(id);
        checkAccess(document, currentUser());
        return documentRepository.findByVersionGroupIdOrderByVersionDesc(document.versionGroupId).stream()
                .map(DocumentDtos::from).toList();
    }

    @Transactional
    public DocumentDtos.View restore(UUID id) {
        Document document = getEntity(id);
        checkAccess(document, currentUser());
        documentRepository.findByVersionGroupIdOrderByVersionDesc(document.versionGroupId)
                .forEach(item -> item.active = false);
        document.active = true;
        recordAudit(document, "RESTORE", "Restored document version " + document.version, currentUser());
        return DocumentDtos.from(documentRepository.save(document));
    }

    @Transactional
    public void delete(UUID id) {
        Document document = getEntity(id);
        document.active = false;
        recordAudit(document, "DELETE", "Deleted document " + document.originalFileName, currentUser());
        auditService.log(AuditAction.DELETE, "Document", id, "Deleted document " + document.originalFileName);
        documentRepository.save(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.AuditView> auditHistory(UUID id) {
        return documentAuditRepository.findByDocumentIdOrderByOccurredAtDesc(id).stream().map(DocumentDtos::fromAudit).toList();
    }

    public Document getEntity(UUID id) {
        return documentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Document", id));
    }

    private boolean canAccess(Document document, User user) {
        if (document.accessLevel == AccessLevel.PUBLIC || document.accessLevel == AccessLevel.INTERNAL) {
            return true;
        }
        if (user != null && document.uploadedBy != null && document.uploadedBy.id.equals(user.id)) {
            return true;
        }
        if (user != null && user.roles.stream().map(role -> role.name)
                .anyMatch(role -> role == AppRole.SUPER_ADMIN || role == AppRole.RESEARCH_DIRECTOR
                        || role == AppRole.RESEARCH_COORDINATOR || role == AppRole.FINANCE_OFFICER)) {
            return true;
        }
        Long projectId = resolveProjectId(document);
        Long researcherId = user == null || user.researcher == null ? null : user.researcher.id;
        return projectId != null && researcherId != null
                && memberRepository.existsByProjectIdAndResearcherId(projectId, researcherId);
    }

    private Long resolveProjectId(Document document) {
        try {
            Long id = Long.valueOf(document.entityId);
            return switch (document.entityType.toLowerCase()) {
                case "researchproject", "project" -> id;
                case "grantapplication", "grant_application" -> grantApplicationRepository.findById(id)
                        .map(application -> application.project.id).orElse(null);
                case "budget" -> budgetRepository.findById(id).map(budget -> budget.project.id).orElse(null);
                default -> null;
            };
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void checkAccess(Document document, User user) {
        if (!canAccess(document, user)) {
            throw new AccessDeniedException("You do not have access to this document");
        }
    }

    private User currentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private void recordAudit(Document document, String action, String details, User user) {
        DocumentAudit audit = new DocumentAudit();
        audit.document = document;
        audit.action = action;
        audit.actor = user;
        audit.details = details;
        audit.occurredAt = Instant.now();
        documentAuditRepository.save(audit);
    }

    private String safeName(String name) {
        String base = Paths.get(name == null ? "document" : name).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String checksum(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
