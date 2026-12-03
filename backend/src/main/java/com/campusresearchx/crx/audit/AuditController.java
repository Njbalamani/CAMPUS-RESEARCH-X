package com.campusresearchx.crx.audit;

import com.campusresearchx.crx.common.CsvWriter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/audit/logs")
@Tag(name = "Audit", description = "Security and business audit trail")
public class AuditController {

    private static final List<String> EXPORT_HEADER = List.of(
            "timestamp", "actor", "action", "entity type", "entity id", "description", "IP address");

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    public Page<AuditLog> search(@RequestParam(required = false) String entityType,
                                 @RequestParam(required = false) String action,
                                 @RequestParam(required = false) String actorEmail,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                                 @PageableDefault(size = 30, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return auditService.search(entityType, action, actorEmail, from, to, pageable);
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR')")
    @Operation(summary = "Export audit logs as CSV")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String entityType,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(required = false) String actorEmail,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        List<List<String>> rows = auditService.export(entityType, action, actorEmail, from, to).stream()
                .map(log -> List.of(
                        log.occurredAt == null ? "" : log.occurredAt.toString(),
                        log.actorEmail == null ? "" : log.actorEmail,
                        log.action == null ? "" : log.action,
                        log.entityType == null ? "" : log.entityType,
                        log.entityId == null ? "" : log.entityId,
                        log.details == null ? "" : log.details,
                        log.ipAddress == null ? "" : log.ipAddress))
                .toList();
        return CsvWriter.response("audit-logs.csv", CsvWriter.write(EXPORT_HEADER, rows));
    }
}
