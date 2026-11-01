package com.pomegranate.backend.repository;

import com.pomegranate.backend.entity.ExpertReview;
import com.pomegranate.backend.entity.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpertReviewRepository extends JpaRepository<ExpertReview, Long> {
    List<ExpertReview> findByScanId(Long scanId);
    List<ExpertReview> findByReviewStatusOrderByReviewedAtDesc(ReviewStatus reviewStatus);

    @Query("SELECT r FROM ExpertReview r JOIN FETCH r.scan s JOIN FETCH r.expertUser u ORDER BY r.reviewedAt DESC")
    List<ExpertReview> findAllWithScanAndExpert();

    @Query("SELECT r FROM ExpertReview r WHERE r.scan.id = :scanId ORDER BY r.reviewedAt DESC")
    List<ExpertReview> findLatestByScanId(@Param("scanId") Long scanId);
}
