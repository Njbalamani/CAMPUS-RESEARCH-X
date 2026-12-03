package com.campusresearchx.crx.publications;

import com.campusresearchx.crx.common.DomainEnums.PublicationStatus;
import com.campusresearchx.crx.common.DomainEnums.PublicationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PublicationDtos {

    private PublicationDtos() {
    }

    public record Request(@NotBlank String title,
                          String abstractText,
                          @NotNull PublicationType type,
                          String journalName,
                          String conferenceName,
                          String volume,
                          String issue,
                          String pages,
                          String doi,
                          String url,
                          LocalDate publicationDate,
                          Long projectId) {
    }

    public record AuthorRequest(@NotNull Long researcherId, Integer authorOrder, boolean correspondingAuthor) {
    }

    public record DecisionRequest(boolean approved, String comments, LocalDate publicationDate) {
    }

    public record AuthorView(Long id, Long researcherId, String researcherName, Integer authorOrder, boolean correspondingAuthor) {
    }

    public record HistoryView(Long id, PublicationStatus fromStatus, PublicationStatus toStatus, String action,
                              String actorEmail, String comments, Instant occurredAt) {
    }

    public record Summary(Long id, String title, PublicationType type, PublicationStatus status, String journalName,
                          String conferenceName, String doi, LocalDate publicationDate, Long projectId, String projectTitle) {
    }

    public record Detail(Long id, String title, String abstractText, PublicationType type, String journalName,
                         String conferenceName, String volume, String issue, String pages, String doi, String url,
                         LocalDate publicationDate, PublicationStatus status, Long projectId, String projectTitle,
                         List<AuthorView> authors, List<HistoryView> history) {
    }
}
