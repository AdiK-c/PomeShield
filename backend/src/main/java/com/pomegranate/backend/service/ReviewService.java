package com.pomegranate.backend.service;

import com.pomegranate.backend.dto.request.UpdateReviewRequest;
import com.pomegranate.backend.dto.response.ReviewCaseResponseDto;
import com.pomegranate.backend.entity.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.ExpertReviewRepository;
import com.pomegranate.backend.repository.ScanRepository;
import com.pomegranate.backend.repository.SeverityResultRepository;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.service.marketplace.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReviewService {

    private final ExpertReviewRepository reviewRepository;
    private final ScanRepository scanRepository;
    private final UserRepository userRepository;
    private final SeverityResultRepository severityResultRepository;
    private final NotificationService notificationService;

    @Autowired
    public ReviewService(
            ExpertReviewRepository reviewRepository,
            ScanRepository scanRepository,
            UserRepository userRepository,
            SeverityResultRepository severityResultRepository,
            NotificationService notificationService) {
        this.reviewRepository = reviewRepository;
        this.scanRepository = scanRepository;
        this.userRepository = userRepository;
        this.severityResultRepository = severityResultRepository;
        this.notificationService = notificationService;
    }

    public ReviewService(
            ExpertReviewRepository reviewRepository,
            ScanRepository scanRepository,
            UserRepository userRepository,
            SeverityResultRepository severityResultRepository) {
        this(reviewRepository, scanRepository, userRepository, severityResultRepository, null);
    }

    @Transactional(readOnly = true)
    public List<ReviewCaseResponseDto> getAllReviews(String statusFilter) {
        List<ExpertReview> reviews;
        if (statusFilter != null && !statusFilter.isBlank()) {
            try {
                ReviewStatus status = ReviewStatus.valueOf(statusFilter.trim().toUpperCase());
                reviews = reviewRepository.findByReviewStatusOrderByReviewedAtDesc(status);
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid review status filter: " + statusFilter);
            }
        } else {
            reviews = reviewRepository.findAllWithScanAndExpert();
        }

        List<ReviewCaseResponseDto> dtoList = new ArrayList<>();
        for (ExpertReview r : reviews) {
            dtoList.add(mapToDto(r));
        }
        return dtoList;
    }

    @Transactional(readOnly = true)
    public ReviewCaseResponseDto getReviewById(Long reviewId) {
        ExpertReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Expert review not found with id: " + reviewId));
        return mapToDto(review);
    }

    @Transactional
    public ReviewCaseResponseDto updateReview(Long reviewId, UpdateReviewRequest request, String expertUsername) {
        ExpertReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Expert review not found with id: " + reviewId));

        User expert = userRepository.findByUsername(expertUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Expert user not found: " + expertUsername));

        ReviewStatus newStatus;
        try {
            newStatus = ReviewStatus.valueOf(request.getReviewStatus().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid review status: " + request.getReviewStatus() + ". Allowed: APPROVED, CORRECTED, REJECTED");
        }

        review.setExpertUser(expert);
        review.setReviewStatus(newStatus);
        review.setVerifiedDiseaseClass(request.getVerifiedDiseaseClass().trim().toLowerCase());
        if (request.getExpertComments() != null) {
            review.setExpertComments(request.getExpertComments().trim());
        }
        review.setReviewedAt(Instant.now());

        ExpertReview saved = reviewRepository.save(review);

        // Update or create manual SeverityResult if manual estimation was provided
        Scan scan = review.getScan();
        if (request.getSeverityGrade() != null || request.getEstimatedAffectedPercentage() != null || request.getAffectedRegions() != null) {
            SeverityResult sev = scan.getSeverityResult();
            if (sev == null) {
                sev = new SeverityResult();
                sev.setScan(scan);
            }
            if (request.getSeverityGrade() != null && !request.getSeverityGrade().isBlank()) {
                sev.setSeverityGrade(request.getSeverityGrade().trim().toUpperCase());
            }
            if (request.getEstimatedAffectedPercentage() != null) {
                sev.setAffectedPercentage(Math.max(0.0, Math.min(100.0, request.getEstimatedAffectedPercentage())));
            }
            StringBuilder noteSb = new StringBuilder("MANUAL_EXPERT_ESTIMATE | Reviewer: ").append(expert.getFullName());
            if (request.getAffectedRegions() != null && !request.getAffectedRegions().isBlank()) {
                noteSb.append(" | Regions: ").append(request.getAffectedRegions().trim());
            }
            if (request.getExpertComments() != null && !request.getExpertComments().isBlank()) {
                noteSb.append(" | Notes: ").append(request.getExpertComments().trim());
            }
            sev.setNotes(noteSb.toString());
            sev = severityResultRepository.save(sev);
            scan.setSeverityResult(sev);
        }

        if (notificationService != null && scan != null && scan.getUser() != null) {
            try {
                notificationService.sendNotification(
                        scan.getUser(),
                        "EXPERT_REVIEW_COMPLETED",
                        "Expert Review Completed",
                        String.format("Expert %s reviewed scan #%d. Diagnosis: %s.",
                                expert.getFullName() != null ? expert.getFullName() : expertUsername,
                                scan.getId(),
                                review.getVerifiedDiseaseClass()),
                        "EXPERT_REVIEW",
                        "/history",
                        "SCAN",
                        scan.getId()
                );
            } catch (Exception ignored) {
            }
        }

        return mapToDto(saved);
    }

    @Transactional
    public ExpertReview createInitialReviewForUncertainScan(Scan scan, User expert, String initialReason) {
        Prediction pred = scan.getPrediction();
        String initialDiagnosis = pred != null ? pred.getFinalDiagnosis() : "uncertain";

        ExpertReview review = new ExpertReview(
                scan,
                expert,
                initialDiagnosis,
                ReviewStatus.APPROVED,
                initialReason
        );
        return reviewRepository.save(review);
    }

    private ReviewCaseResponseDto mapToDto(ExpertReview r) {
        ReviewCaseResponseDto dto = new ReviewCaseResponseDto();
        dto.setReviewId(r.getId());
        dto.setScanId(r.getScan().getId());
        dto.setExpertId(r.getExpertUser().getId());
        dto.setExpertName(r.getExpertUser().getFullName());
        dto.setVerifiedDiseaseClass(r.getVerifiedDiseaseClass());
        dto.setReviewStatus(r.getReviewStatus().name());
        dto.setExpertComments(r.getExpertComments());
        dto.setReviewedAt(r.getReviewedAt());

        if (r.getScan().getPrediction() != null) {
            dto.setOriginalPredictedClass(r.getScan().getPrediction().getFinalDiagnosis());
            dto.setModelsAgreed(r.getScan().getPrediction().getClassifiersAgreed());
            dto.setUncertaintyReason(r.getScan().getPrediction().getUncertaintyReason());
        }

        if (r.getScan().getSeverityResult() != null) {
            SeverityResult s = r.getScan().getSeverityResult();
            dto.setSeverityGrade(s.getSeverityGrade());
            dto.setEstimatedAffectedPercentage(s.getAffectedPercentage());
            if (s.getNotes() != null && s.getNotes().contains("Regions: ")) {
                try {
                    String part = s.getNotes().substring(s.getNotes().indexOf("Regions: ") + 9);
                    if (part.contains(" | ")) {
                        part = part.substring(0, part.indexOf(" | "));
                    }
                    dto.setAffectedRegions(part.trim());
                } catch (Exception ignored) {}
            }
        }

        return dto;
    }
}
