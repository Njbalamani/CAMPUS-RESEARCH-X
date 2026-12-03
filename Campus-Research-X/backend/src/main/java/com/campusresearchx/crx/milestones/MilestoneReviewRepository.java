package com.campusresearchx.crx.milestones;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MilestoneReviewRepository extends JpaRepository<MilestoneReview, Long> {

    List<MilestoneReview> findByMilestoneIdOrderByReviewedAtDesc(Long milestoneId);
}
