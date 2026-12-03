package com.campusresearchx.crx.publications;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PublicationHistoryRepository extends JpaRepository<PublicationHistory, Long> {

    List<PublicationHistory> findByPublicationIdOrderByOccurredAtDesc(Long publicationId);
}
