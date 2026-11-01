package com.pomegranate.backend.service;

import com.pomegranate.backend.client.ai.AiServiceClient;
import com.pomegranate.backend.client.ai.dto.AiPredictResponse;
import com.pomegranate.backend.dto.response.ScanResponseDto;
import com.pomegranate.backend.entity.*;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.exception.UnauthorizedException;
import com.pomegranate.backend.repository.ExpertReviewRepository;
import com.pomegranate.backend.repository.ScanRepository;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.service.marketplace.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ScanService {

    private static final Logger log = LoggerFactory.getLogger(ScanService.class);

    private final ScanRepository scanRepository;
    private final UserRepository userRepository;
    private final ExpertReviewRepository expertReviewRepository;
    private final FileStorageService fileStorageService;
    private final AiServiceClient aiServiceClient;
    private final NotificationService notificationService;

    @Autowired
    public ScanService(
            ScanRepository scanRepository,
            UserRepository userRepository,
            ExpertReviewRepository expertReviewRepository,
            FileStorageService fileStorageService,
            AiServiceClient aiServiceClient,
            NotificationService notificationService) {
        this.scanRepository = scanRepository;
        this.userRepository = userRepository;
        this.expertReviewRepository = expertReviewRepository;
        this.fileStorageService = fileStorageService;
        this.aiServiceClient = aiServiceClient;
        this.notificationService = notificationService;
    }

    public ScanService(
            ScanRepository scanRepository,
            UserRepository userRepository,
            ExpertReviewRepository expertReviewRepository,
            FileStorageService fileStorageService,
            AiServiceClient aiServiceClient) {
        this(scanRepository, userRepository, expertReviewRepository, fileStorageService, aiServiceClient, null);
    }

    @Transactional
    public ScanResponseDto processScan(
            MultipartFile file,
            String username,
            String organType,
            String plotIdentifier,
            Double latitude,
            Double longitude,
            String language,
            String requestId) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + username));

        fileStorageService.validateImageFile(file);

        byte[] imageBytes;
        try {
            imageBytes = file.getBytes();
        } catch (IOException ex) {
            throw new RuntimeException("Could not read uploaded image bytes", ex);
        }

        // 1. Call AI microservice
        AiPredictResponse aiResponse;
        if ("LEAF".equalsIgnoreCase(organType)) {
            aiResponse = aiServiceClient.predict(
                    imageBytes, file.getOriginalFilename(), language, requestId, "LEAF"
            );
        } else {
            aiResponse = aiServiceClient.predict(
                    imageBytes, file.getOriginalFilename(), language, requestId
            );
        }

        // 2. Persist uploaded file safely
        String savedImagePath = fileStorageService.storeFile(file);

        // 3. Create Scan entity
        Scan scan = new Scan(user, savedImagePath, organType, plotIdentifier, latitude, longitude);
        scan.setStatus(ScanStatus.COMPLETED);

        // 4. Create Prediction entity
        Prediction pred = new Prediction();
        pred.setScan(scan);

        if (aiResponse.getPredictions() != null) {
            if (aiResponse.getPredictions().getXgboost() != null) {
                pred.setXgbPredictedClass(aiResponse.getPredictions().getXgboost().getClassName());
                pred.setXgbConfidence(aiResponse.getPredictions().getXgboost().getMaxProbability() != null ?
                        aiResponse.getPredictions().getXgboost().getMaxProbability() : 0.0);
            }
            if (aiResponse.getPredictions().getRidge() != null) {
                pred.setRidgePredictedClass(aiResponse.getPredictions().getRidge().getClassName());
                pred.setRidgeConfidence(aiResponse.getPredictions().getRidge().getMarginGap() != null ?
                        aiResponse.getPredictions().getRidge().getMarginGap() : 0.0);
            }
        }

        if (aiResponse.getDecision() != null) {
            pred.setFinalDiagnosis(aiResponse.getDecision().getFinalClass() != null ?
                    aiResponse.getDecision().getFinalClass() : "uncertain");
            pred.setClassifiersAgreed(aiResponse.getDecision().getModelsAgreed() != null ?
                    aiResponse.getDecision().getModelsAgreed() : false);
            pred.setIsUncertain(aiResponse.getDecision().getReviewRequired() != null ?
                    aiResponse.getDecision().getReviewRequired() : false);

            if (aiResponse.getDecision().getRejectionReasons() != null && !aiResponse.getDecision().getRejectionReasons().isEmpty()) {
                pred.setUncertaintyReason(String.join("; ", aiResponse.getDecision().getRejectionReasons()));
            }
        } else {
            pred.setFinalDiagnosis("uncertain");
            pred.setClassifiersAgreed(false);
            pred.setIsUncertain(true);
        }

        scan.setPrediction(pred);

        // 5. Create SeverityResult entity
        SeverityResult severityResult = new SeverityResult();
        severityResult.setScan(scan);
        if (aiResponse.getSeverity() != null) {
            severityResult.setAffectedPercentage(aiResponse.getSeverity().getAffectedAreaPercentage() != null ?
                    aiResponse.getSeverity().getAffectedAreaPercentage() : 0.0);
            severityResult.setSeverityGrade(aiResponse.getSeverity().getSeverityGrade() != null ?
                    aiResponse.getSeverity().getSeverityGrade() : "HEALTHY");
            severityResult.setNotes(aiResponse.getSeverity().getReason());
        }
        scan.setSeverityResult(severityResult);

        Scan savedScan = scanRepository.save(scan);

        if (notificationService != null) {
            try {
                String diagnosis = pred.getFinalDiagnosis() != null ? pred.getFinalDiagnosis() : "uncertain";
                boolean isHealthy = "healthy".equalsIgnoreCase(diagnosis);
                String category = isHealthy ? "SCAN_RESULT" : "DISEASE_ALERT";
                String title = isHealthy ? "Scan Result: Healthy Crop" : "Disease Alert: " + diagnosis.replace('_', ' ');
                String sevGrade = severityResult.getSeverityGrade() != null ? severityResult.getSeverityGrade() : "HEALTHY";
                String message = String.format("Scan #%d for %s diagnosed as %s (Severity: %s).",
                        savedScan.getId(),
                        organType != null ? organType.toLowerCase() : "crop",
                        diagnosis,
                        sevGrade);

                notificationService.sendNotification(
                        user,
                        "SCAN_COMPLETED",
                        title,
                        message,
                        category,
                        "/history",
                        "SCAN",
                        savedScan.getId()
                );

                if (Boolean.TRUE.equals(pred.getIsUncertain())) {
                    notificationService.notifyAdmins(
                            "EXPERT_REVIEW_FLAGGED",
                            "Uncertain Scan Flagged for Review",
                            String.format("Scan #%d by %s flagged for expert review: %s", savedScan.getId(), user.getUsername(), pred.getUncertaintyReason()),
                            "SCAN",
                            savedScan.getId()
                    );
                }
            } catch (Exception ex) {
                log.warn("Non-blocking notification error after scan #{}: {}", savedScan.getId(), ex.getMessage());
            }
        }

        Long reviewId = null;
        if (Boolean.TRUE.equals(pred.getIsUncertain())) {
            // Auto-queue into expert review table
            ExpertReview initialReview = new ExpertReview(
                    savedScan,
                    user,
                    pred.getFinalDiagnosis(),
                    ReviewStatus.APPROVED,
                    "Automated uncertainty flag: " + pred.getUncertaintyReason()
            );
            ExpertReview savedReview = expertReviewRepository.save(initialReview);
            reviewId = savedReview.getId();
        }

        return mapToDto(savedScan, aiResponse, reviewId);
    }

    @Transactional(readOnly = true)
    public ScanResponseDto getScanById(Long scanId, String username, Role userRole) {
        Scan scan = scanRepository.findByIdWithDetails(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("Scan record not found with id: " + scanId));

        validateOwnershipOrRole(scan, username, userRole);
        return mapToDto(scan, null, null);
    }

    @Transactional(readOnly = true)
    public List<ScanResponseDto> getUserScans(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        List<Scan> scans = scanRepository.findByUserIdOrderByScannedAtDesc(user.getId());
        return scans.stream()
                .map(s -> mapToDto(s, null, null))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ScanResponseDto> getUserScansPaged(String username, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        return scanRepository.findByUserIdOrderByScannedAtDesc(user.getId(), pageable)
                .map(s -> mapToDto(s, null, null));
    }

    @Transactional(readOnly = true)
    public Scan getScanEntity(Long scanId, String username, Role userRole) {
        Scan scan = scanRepository.findByIdWithDetails(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("Scan record not found with id: " + scanId));
        validateOwnershipOrRole(scan, username, userRole);
        return scan;
    }

    @Transactional(readOnly = true)
    public com.pomegranate.backend.client.ai.dto.AiExplainResponse getScanExplanation(
            Long scanId, String username, Role userRole, String targetClass) {
        Scan scan = getScanEntity(scanId, username, userRole);
        if (scan.getImagePath() == null) {
            throw new ResourceNotFoundException("Scan image not available");
        }
        java.io.File file = new java.io.File(scan.getImagePath());
        if (!file.exists() || !file.canRead()) {
            throw new ResourceNotFoundException("Stored image file not found on disk");
        }
        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
            String diagClass = (targetClass != null && !targetClass.isBlank()) ? targetClass :
                    (scan.getPrediction() != null ? scan.getPrediction().getFinalDiagnosis() : "healthy");
            return aiServiceClient.explain(bytes, file.getName(), diagClass, java.util.UUID.randomUUID().toString());
        } catch (IOException e) {
            throw new RuntimeException("Could not read stored scan image for explanation", e);
        }
    }

    @Transactional
    public void deleteScan(Long scanId, String username, Role userRole) {
        Scan scan = scanRepository.findById(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("Scan not found with id: " + scanId));

        validateOwnershipOrRole(scan, username, userRole);
        scanRepository.delete(scan);
        log.info("Scan id={} deleted by user={}", scanId, username);
    }

    private void validateOwnershipOrRole(Scan scan, String username, Role userRole) {
        if (userRole == Role.ROLE_ADMIN || userRole == Role.ROLE_EXPERT) {
            return;
        }
        if (!scan.getUser().getUsername().equals(username)) {
            throw new UnauthorizedException("Access denied: You do not own this scan record");
        }
    }

    private ScanResponseDto mapToDto(Scan scan, AiPredictResponse aiResponse, Long reviewId) {
        ScanResponseDto dto = new ScanResponseDto();
        dto.setScanId(scan.getId());
        dto.setStatus(scan.getStatus().name());
        dto.setOrganType(scan.getOrganType());
        dto.setPlotIdentifier(scan.getPlotIdentifier());
        dto.setScannedAt(scan.getScannedAt());
        dto.setImagePath(scan.getImagePath());
        dto.setReviewId(reviewId);

        ScanResponseDto.PredictionSummary predSummary = new ScanResponseDto.PredictionSummary();
        if (scan.getPrediction() != null) {
            Prediction p = scan.getPrediction();
            predSummary.setXgboostClass(p.getXgbPredictedClass());
            predSummary.setXgboostConfidence(p.getXgbConfidence());
            predSummary.setRidgeClass(p.getRidgePredictedClass());
            predSummary.setRidgeConfidence(p.getRidgeConfidence());
            predSummary.setFinalDiagnosis(p.getFinalDiagnosis());
            predSummary.setModelsAgreed(p.getClassifiersAgreed());
            predSummary.setReviewRequired(p.getIsUncertain());
            predSummary.setUncertaintyReason(p.getUncertaintyReason());
            predSummary.setDecisionStatus(p.getIsUncertain() ? "REVIEW_REQUIRED" : "PREDICTION_ACCEPTED");
        }

        if (aiResponse != null && aiResponse.getPredictions() != null) {
            if (aiResponse.getPredictions().getXgboost() != null) {
                predSummary.setXgboostProbabilities(aiResponse.getPredictions().getXgboost().getProbabilities());
            }
            if (aiResponse.getPredictions().getRidge() != null) {
                predSummary.setRidgeDecisionScores(aiResponse.getPredictions().getRidge().getDecisionScores());
            }
        }
        dto.setPredictions(predSummary);

        ScanResponseDto.SeveritySummary sevSummary = new ScanResponseDto.SeveritySummary();
        if (scan.getSeverityResult() != null) {
            SeverityResult s = scan.getSeverityResult();
            sevSummary.setAffectedPercentage(s.getAffectedPercentage());
            sevSummary.setSeverityGrade(s.getSeverityGrade());
            sevSummary.setNotes(s.getNotes());
            if (s.getNotes() != null && s.getNotes().contains("MANUAL_EXPERT_ESTIMATE")) {
                sevSummary.setStatus("MANUAL_EXPERT_ESTIMATE");
                sevSummary.setAssessmentMethod("MANUAL_VISUAL_ESTIMATE");
                sevSummary.setReviewerName(extractFromNotes(s.getNotes(), "Reviewer: "));
                sevSummary.setAffectedRegions(extractFromNotes(s.getNotes(), "Regions: "));
            } else {
                sevSummary.setStatus("SEVERITY_UNAVAILABLE");
                sevSummary.setAssessmentMethod("UNAVAILABLE");
                if (sevSummary.getNotes() == null || sevSummary.getNotes().isBlank()) {
                    sevSummary.setNotes("Automated pixel-level surface lesion quantification is unavailable on this baseline dataset.");
                }
            }
        } else {
            sevSummary.setStatus("SEVERITY_UNAVAILABLE");
            sevSummary.setAssessmentMethod("UNAVAILABLE");
            sevSummary.setNotes("Automated pixel-level surface lesion quantification is unavailable on this baseline dataset.");
        }
        dto.setSeverity(sevSummary);

        if (aiResponse != null && aiResponse.getAdvisory() != null) {
            ScanResponseDto.AdvisorySummary advSummary = new ScanResponseDto.AdvisorySummary();
            advSummary.setStatus(aiResponse.getAdvisory().getStatus());
            advSummary.setDiseaseId(aiResponse.getAdvisory().getDiseaseId());
            advSummary.setCommonName(aiResponse.getAdvisory().getCommonName());
            advSummary.setSymptoms(aiResponse.getAdvisory().getSymptoms());
            advSummary.setSourceOrganization(aiResponse.getAdvisory().getSourceOrganization());
            dto.setAdvisory(advSummary);
        }

        if (aiResponse != null && aiResponse.getWarnings() != null) {
            dto.setWarnings(aiResponse.getWarnings());
        }

        return dto;
    }

    private String extractFromNotes(String notes, String key) {
        if (notes == null || !notes.contains(key)) return null;
        try {
            int start = notes.indexOf(key) + key.length();
            int end = notes.indexOf(" | ", start);
            return (end > start) ? notes.substring(start, end).trim() : notes.substring(start).trim();
        } catch (Exception e) {
            return null;
        }
    }
}
