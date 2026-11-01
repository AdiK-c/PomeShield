package com.pomegranate.backend.service;

import com.pomegranate.backend.dto.response.AdvisoryResponseDto;
import com.pomegranate.backend.entity.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.exception.UnauthorizedException;
import com.pomegranate.backend.repository.ExpertReviewRepository;
import com.pomegranate.backend.repository.ScanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfReportServiceTest {

    @Mock
    private ScanRepository scanRepository;

    @Mock
    private AdvisoryService advisoryService;

    @Mock
    private ExpertReviewRepository expertReviewRepository;

    private PdfReportService pdfReportService;
    private User testFarmer;
    private Scan testScan;

    @BeforeEach
    void setUp() {
        pdfReportService = new PdfReportService(scanRepository, advisoryService, expertReviewRepository);

        testFarmer = new User("farmer_ramesh", "ramesh@example.com", "hash", "Ramesh Patil", "+919876543210", "mr", Role.ROLE_FARMER);
        testFarmer.setId(10L);

        testScan = new Scan(testFarmer, "/storage/uploads/sample.jpg", "FRUIT", "Plot-North-4", 18.5204, 73.8567);
        testScan.setId(100L);
        testScan.setStatus(ScanStatus.COMPLETED);
        testScan.setScannedAt(Instant.now());

        Prediction pred = new Prediction();
        pred.setScan(testScan);
        pred.setXgbPredictedClass("bacterial_blight");
        pred.setXgbConfidence(0.924);
        pred.setRidgePredictedClass("bacterial_blight");
        pred.setRidgeConfidence(1.85);
        pred.setFinalDiagnosis("bacterial_blight");
        pred.setClassifiersAgreed(true);
        pred.setIsUncertain(false);
        testScan.setPrediction(pred);

        SeverityResult sev = new SeverityResult();
        sev.setScan(testScan);
        sev.setAffectedPercentage(0.0);
        sev.setSeverityGrade("HEALTHY");
        sev.setNotes("Automated pixel-level lesion annotations absent");
        testScan.setSeverityResult(sev);
    }

    @Test
    @DisplayName("Should generate a valid English diagnostic health bulletin PDF")
    void testGenerateEnglishReport() {
        when(scanRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(testScan));

        AdvisoryResponseDto advDto = new AdvisoryResponseDto();
        advDto.setDiseaseId("bacterial_blight");
        advDto.setLanguage("en");
        advDto.setCommonName("Bacterial Blight / Oily Spot (Telya)");
        advDto.setSymptoms("Small water-soaked dark brown spots with oily sheen on leaves and fruits.");
        advDto.setPreventiveMeasures("Plant certified disease-free tissue-cultured saplings.");
        advDto.setCulturalPractices("Prune and burn infected shoots, maintain orchard sanitation.");
        advDto.setManagementGuidance("Consult ICAR-NRCP extension specialists before chemical treatment.");
        advDto.setSource(new AdvisoryResponseDto.SourceMetadata(
                "Integrated Disease Management",
                "ICAR - National Research Centre on Pomegranate, Solapur",
                "https://nrcpomegranate.icar.gov.in",
                "2023-06-15",
                "2026-10-27"
        ));
        when(advisoryService.getAdvisory("bacterial_blight", "en")).thenReturn(advDto);
        when(expertReviewRepository.findLatestByScanId(100L)).thenReturn(Collections.emptyList());

        byte[] pdfBytes = pdfReportService.generateDiagnosticReport(100L, "en", "farmer_ramesh", Role.ROLE_FARMER);

        assertThat(pdfBytes).isNotNull().isNotEmpty();
        assertThat(pdfBytes.length).isGreaterThan(500);

        try {
            java.nio.file.Path outDir = java.nio.file.Paths.get("../storage/reports");
            java.nio.file.Files.createDirectories(outDir);
            java.nio.file.Files.write(outDir.resolve("pomegranate_health_bulletin_sample_en.pdf"), pdfBytes);
        } catch (Exception ignored) {}

        // Verify PDF Header Magic Bytes (%PDF-1.)
        String header = new String(pdfBytes, 0, 8, StandardCharsets.US_ASCII);
        assertThat(header).startsWith("%PDF-1.");
    }

    @Test
    @DisplayName("Should generate a valid Marathi diagnostic health bulletin PDF with Devanagari characters")
    void testGenerateMarathiReport() {
        when(scanRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(testScan));

        AdvisoryResponseDto advDto = new AdvisoryResponseDto();
        advDto.setDiseaseId("bacterial_blight");
        advDto.setLanguage("mr");
        advDto.setCommonName("बॅक्टेरियल ब्लाइट / तेल्या रोग");
        advDto.setSymptoms("पानांवर लहान, पाणावलेले, गडद तपकिरी ते काळे तेलकट ठिपके दिसतात.");
        advDto.setPreventiveMeasures("प्रमाणित आणि रोगमुक्त उती-संवर्धित कलमांची लागवड करा.");
        advDto.setCulturalPractices("बागेतील रोगट फांद्या गोळा करून बागेबाहेर नेऊन जाळून नष्ट करा.");
        advDto.setManagementGuidance("प्रादुर्भाव तीव्र असल्यास कृषी विज्ञान केंद्रातील तज्ज्ञांशी संपर्क साधा.");
        advDto.setSource(new AdvisoryResponseDto.SourceMetadata(
                "एकात्मिक रोग व्यवस्थापन",
                "भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर",
                "https://nrcpomegranate.icar.gov.in",
                "2023-06-15",
                "2026-10-27"
        ));
        when(advisoryService.getAdvisory("bacterial_blight", "mr")).thenReturn(advDto);
        when(expertReviewRepository.findLatestByScanId(100L)).thenReturn(Collections.emptyList());

        byte[] pdfBytes = pdfReportService.generateDiagnosticReport(100L, "mr", "farmer_ramesh", Role.ROLE_FARMER);

        assertThat(pdfBytes).isNotNull().isNotEmpty();
        assertThat(pdfBytes.length).isGreaterThan(500);

        try {
            java.nio.file.Path outDir = java.nio.file.Paths.get("../storage/reports");
            java.nio.file.Files.createDirectories(outDir);
            java.nio.file.Files.write(outDir.resolve("pomegranate_health_bulletin_sample_mr.pdf"), pdfBytes);
        } catch (Exception ignored) {}

        String header = new String(pdfBytes, 0, 8, StandardCharsets.US_ASCII);
        assertThat(header).startsWith("%PDF-1.");
    }

    @Test
    @DisplayName("Should generate report for uncertain scan with model disagreement and review notes")
    void testGenerateReportWithDisagreementAndReview() {
        testScan.getPrediction().setClassifiersAgreed(false);
        testScan.getPrediction().setIsUncertain(true);
        testScan.getPrediction().setUncertaintyReason("Model Disagreement: XGBoost predicted bacterial_blight but Ridge predicted cercospora");

        User expert = new User("expert_sharma", "sharma@example.com", "hash", "Dr. Sunita Sharma", null, "en", Role.ROLE_EXPERT);
        ExpertReview review = new ExpertReview(testScan, expert, "bacterial_blight", ReviewStatus.CORRECTED, "Confirmed bacterial blight L-shaped lesion under stereomicroscope");

        when(scanRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(testScan));
        when(advisoryService.getAdvisory(anyString(), eq("en"))).thenReturn(new AdvisoryResponseDto());
        when(expertReviewRepository.findLatestByScanId(100L)).thenReturn(List.of(review));

        byte[] pdfBytes = pdfReportService.generateDiagnosticReport(100L, "en", "farmer_ramesh", Role.ROLE_FARMER);
        assertThat(pdfBytes).isNotNull().isNotEmpty();
    }

    @Test
    @DisplayName("Should reject report generation for unsupported language")
    void testRejectInvalidLanguage() {
        assertThatThrownBy(() -> pdfReportService.generateDiagnosticReport(100L, "fr", "farmer_ramesh", Role.ROLE_FARMER))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unsupported report language: 'fr'");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when scan does not exist")
    void testNonexistentScan() {
        when(scanRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pdfReportService.generateDiagnosticReport(999L, "en", "farmer_ramesh", Role.ROLE_FARMER))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Scan record not found with id: 999");
    }

    @Test
    @DisplayName("Should enforce ownership: farmer cannot generate report for another user's scan")
    void testOwnershipEnforcement() {
        when(scanRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(testScan));

        assertThatThrownBy(() -> pdfReportService.generateDiagnosticReport(100L, "en", "other_farmer", Role.ROLE_FARMER))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Access denied: You do not have permission");
    }

    @Test
    @DisplayName("Should allow agronomist expert or admin to generate report for any user's scan")
    void testExpertAccessAllowed() {
        when(scanRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(testScan));
        when(advisoryService.getAdvisory(anyString(), eq("en"))).thenReturn(new AdvisoryResponseDto());
        when(expertReviewRepository.findLatestByScanId(100L)).thenReturn(Collections.emptyList());

        byte[] pdfBytes = pdfReportService.generateDiagnosticReport(100L, "en", "expert_sharma", Role.ROLE_EXPERT);
        assertThat(pdfBytes).isNotNull().isNotEmpty();
    }
}
