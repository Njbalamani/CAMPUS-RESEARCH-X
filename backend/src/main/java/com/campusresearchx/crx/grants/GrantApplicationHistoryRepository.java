package com.campusresearchx.crx.grants;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GrantApplicationHistoryRepository extends JpaRepository<GrantApplicationHistory, Long> {

    List<GrantApplicationHistory> findByApplicationIdOrderByOccurredAtDesc(Long applicationId);
}
