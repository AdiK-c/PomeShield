package com.pomegranate.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "expert_reviews")
public class ExpertReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id", nullable = false)
    private Scan scan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expert_user_id", nullable = false)
    private User expertUser;

    @Column(name = "verified_disease_class", nullable = false, length = 100)
    private String verifiedDiseaseClass;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 30)
    private ReviewStatus reviewStatus = ReviewStatus.APPROVED;

    @Column(name = "expert_comments", columnDefinition = "TEXT")
    private String expertComments;

    @Column(name = "reviewed_at", nullable = false, updatable = false)
    private Instant reviewedAt = Instant.now();

    public ExpertReview() {}

    public ExpertReview(Scan scan, User expertUser, String verifiedDiseaseClass, ReviewStatus reviewStatus, String expertComments) {
        this.scan = scan;
        this.expertUser = expertUser;
        this.verifiedDiseaseClass = verifiedDiseaseClass;
        this.reviewStatus = reviewStatus != null ? reviewStatus : ReviewStatus.APPROVED;
        this.expertComments = expertComments;
        this.reviewedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Scan getScan() { return scan; }
    public void setScan(Scan scan) { this.scan = scan; }

    public User getExpertUser() { return expertUser; }
    public void setExpertUser(User expertUser) { this.expertUser = expertUser; }

    public String getVerifiedDiseaseClass() { return verifiedDiseaseClass; }
    public void setVerifiedDiseaseClass(String verifiedDiseaseClass) { this.verifiedDiseaseClass = verifiedDiseaseClass; }

    public ReviewStatus getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }

    public String getExpertComments() { return expertComments; }
    public void setExpertComments(String expertComments) { this.expertComments = expertComments; }

    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
}
