package com.campusresearchx.crx.audit;

import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(AuditAction action, String entityType, Object entityId, String details) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null && authentication.isAuthenticated() ? authentication.getName() : "system";
        logAs(actor, action, entityType, entityId, details);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAs(String actorEmail, AuditAction action, String entityType, Object entityId, String details) {
        AuditLog log = new AuditLog();
        log.actorEmail = actorEmail;
        log.action = action.name();
        log.entityType = entityType;
        log.entityId = entityId == null ? null : entityId.toString();
        log.details = details;
        log.occurredAt = Instant.now();
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(String entityType, String action, String actorEmail, Instant from, Instant to, Pageable pageable) {
        return repository.findAll(specification(entityType, action, actorEmail, from, to), pageable);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> export(String entityType, String action, String actorEmail, Instant from, Instant to) {
        return repository.findAll(specification(entityType, action, actorEmail, from, to),
                Sort.by(Sort.Direction.DESC, "occurredAt"));
    }

    private Specification<AuditLog> specification(String entityType, String action, String actorEmail,
                                                  Instant from, Instant to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), entityType));
            }
            if (action != null && !action.isBlank()) {
                predicates.add(cb.equal(root.get("action"), action.toUpperCase()));
            }
            if (actorEmail != null && !actorEmail.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("actorEmail")), "%" + actorEmail.toLowerCase() + "%"));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
