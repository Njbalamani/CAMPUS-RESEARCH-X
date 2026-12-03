package com.campusresearchx.crx.collaborations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CollaborationActivityRepository extends JpaRepository<CollaborationActivity, Long> {

    List<CollaborationActivity> findByGroupIdOrderByActivityDateDesc(Long groupId);
}
