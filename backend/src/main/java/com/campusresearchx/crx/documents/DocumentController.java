package com.campusresearchx.crx.documents;

import com.campusresearchx.crx.common.DomainEnums.AccessLevel;
import com.campusresearchx.crx.common.DomainEnums.DocumentCategory;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public Page<DocumentDtos.View> search(@RequestParam(required = false) String search,
                                          @RequestParam(required = false) DocumentCategory category,
                                          @RequestParam(required = false) String entityType,
                                          @RequestParam(required = false) String entityId,
                                          @RequestParam(required = false) AccessLevel accessLevel,
                                          @PageableDefault(size = 20, sort = "uploadedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return documentService.search(search, category, entityType, entityId, accessLevel, pageable);
    }

    @GetMapping("/{id}")
    public DocumentDtos.View findById(@PathVariable UUID id) {
        return documentService.findById(id);
    }

    @GetMapping("/{id}/versions")
    public List<DocumentDtos.View> versions(@PathVariable UUID id) {
        return documentService.versions(id);
    }

    @GetMapping("/{id}/audit")
    public List<DocumentDtos.AuditView> audit(@PathVariable UUID id) {
        return documentService.auditHistory(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID id) {
        DocumentDtos.View metadata = documentService.findById(id);
        Resource resource = documentService.download(id);
        MediaType contentType;
        try {
            contentType = MediaType.parseMediaType(metadata.contentType());
        } catch (Exception ex) {
            contentType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.originalFileName().replace("\"", "") + "\"")
                .body(resource);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentDtos.View upload(@RequestParam("file") MultipartFile file,
                                     @RequestParam("category") DocumentCategory category,
                                     @RequestParam("entityType") String entityType,
                                     @RequestParam("entityId") String entityId,
                                     @RequestParam(required = false, defaultValue = "INTERNAL") AccessLevel accessLevel,
                                     @RequestParam(required = false) UUID versionOf) {
        return documentService.upload(file, category, entityType, entityId, accessLevel, versionOf);
    }

    @PostMapping("/{id}/restore")
    public DocumentDtos.View restore(@PathVariable UUID id) {
        return documentService.restore(id);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        documentService.delete(id);
    }
}
