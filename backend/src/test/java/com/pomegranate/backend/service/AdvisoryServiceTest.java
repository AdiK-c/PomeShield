package com.pomegranate.backend.service;

import com.pomegranate.backend.dto.response.AdvisoryResponseDto;
import com.pomegranate.backend.entity.Advisory;
import com.pomegranate.backend.repository.AdvisoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvisoryServiceTest {

    @Mock
    private AdvisoryRepository advisoryRepository;

    private AdvisoryService advisoryService;

    @BeforeEach
    void setUp() {
        advisoryService = new AdvisoryService(advisoryRepository);
    }

    @Test
    @DisplayName("Should return verified English advisory with ICAR-NRCP source metadata")
    void testGetAdvisoryEnglish() {
        Advisory adv = new Advisory();
        adv.setDiseaseKey("bacterial_blight");
        adv.setLanguageCode("en");
        adv.setDiseaseCommonName("Bacterial Blight / Oily Spot (Telya)");
        adv.setCausalOrganism("Xanthomonas axonopodis pv. punicae");
        adv.setSymptoms("Small water-soaked dark brown spots on leaves...");
        adv.setPreventiveMeasures("Plant certified disease-free saplings...");
        adv.setCulturalPractices("Prune and burn infected shoots...");
        adv.setManagementGuidance("Apply Copper Oxychloride combined with Streptocycline...");
        adv.setTrustedSource("ICAR - National Research Centre on Pomegranate, Solapur");
        adv.setSourceUrl("https://nrcpomegranate.icar.gov.in");
        adv.setLastReviewedDate(LocalDate.of(2026, 6, 15));

        when(advisoryRepository.findByDiseaseKeyAndLanguageCode("bacterial_blight", "en"))
                .thenReturn(Optional.of(adv));

        AdvisoryResponseDto dto = advisoryService.getAdvisory("bacterial_blight", "en");

        assertThat(dto).isNotNull();
        assertThat(dto.getDiseaseId()).isEqualTo("bacterial_blight");
        assertThat(dto.getLanguage()).isEqualTo("en");
        assertThat(dto.getCommonName()).contains("Telya");
        assertThat(dto.getSource().getOrganization()).contains("Solapur");
        assertThat(dto.getReviewStatus()).isEqualTo("verified");
        assertThat(dto.getMonitoringGuidance()).isNotBlank();
        assertThat(dto.getCulturalPractices()).isNotBlank();
    }

    @Test
    @DisplayName("Should return verified Marathi advisory with localized Marathi terms")
    void testGetAdvisoryMarathi() {
        Advisory adv = new Advisory();
        adv.setDiseaseKey("bacterial_blight");
        adv.setLanguageCode("mr");
        adv.setDiseaseCommonName("बॅक्टेरियल ब्लाइट / तेल्या रोग");
        adv.setCausalOrganism("Xanthomonas axonopodis pv. punicae");
        adv.setSymptoms("पानांवर लहान, पाणावलेले, गडद तपकिरी ते काळे तेलकट ठिपके दिसतात...");
        adv.setPreventiveMeasures("प्रमाणित उती-संवर्धित कलमांची लागवड करा...");
        adv.setCulturalPractices("बागेतील रोगट फांद्या गोळा करून नष्ट करा...");
        adv.setManagementGuidance("कॉपर ऑक्सिक्लोराईड अधिक स्ट्रेप्टोमायसीन सल्फेट ची फवारणी करा...");
        adv.setTrustedSource("भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर");
        adv.setSourceUrl("https://nrcpomegranate.icar.gov.in");
        adv.setLastReviewedDate(LocalDate.of(2026, 6, 15));

        when(advisoryRepository.findByDiseaseKeyAndLanguageCode("bacterial_blight", "mr"))
                .thenReturn(Optional.of(adv));

        AdvisoryResponseDto dto = advisoryService.getAdvisory("bacterial_blight", "mr");

        assertThat(dto).isNotNull();
        assertThat(dto.getDiseaseId()).isEqualTo("bacterial_blight");
        assertThat(dto.getLanguage()).isEqualTo("mr");
        assertThat(dto.getCommonName()).contains("तेल्या रोग");
        assertThat(dto.getReviewStatus()).isEqualTo("verified");
        assertThat(dto.getMonitoringGuidance()).isNotBlank();
        assertThat(dto.getCulturalPractices()).isNotBlank();
    }

    @Test
    @DisplayName("Should return safe fallback when advisory entry is not found")
    void testGetAdvisoryMissingEntryFallback() {
        when(advisoryRepository.findByDiseaseKeyAndLanguageCode("unknown_fungus", "en"))
                .thenReturn(Optional.empty());

        AdvisoryResponseDto dto = advisoryService.getAdvisory("unknown_fungus", "en");

        assertThat(dto).isNotNull();
        assertThat(dto.getReviewStatus()).isEqualTo("pending_review");
        assertThat(dto.getManagementGuidance()).contains("Consult your local agricultural extension officer");
        assertThat(dto.getSymptoms()).isNotBlank();
        assertThat(dto.getPreventiveMeasures()).isNotBlank();
        assertThat(dto.getCulturalPractices()).isNotBlank();
        assertThat(dto.getMonitoringGuidance()).isNotBlank();
        assertThat(dto.getSymptoms()).doesNotContain("No verified symptom catalog exists");
    }

    @Test
    @DisplayName("Should return complete bilingual guidance for all 5 supported classes from catalog")
    void testAllSupportedClassesBilingualCompleteness() {
        List<String> classes = Arrays.asList("bacterial_blight", "anthracnose", "cercospora", "alternaria", "healthy");
        for (String cls : classes) {
            for (String lang : Arrays.asList("en", "mr")) {
                AdvisoryResponseDto dto = advisoryService.getAdvisory(cls, lang);
                assertThat(dto).isNotNull();
                assertThat(dto.getDiseaseId()).isEqualTo(cls);
                assertThat(dto.getLanguage()).isEqualTo(lang);
                assertThat(dto.getCommonName()).isNotBlank();
                assertThat(dto.getSymptoms()).isNotBlank();
                assertThat(dto.getPreventiveMeasures()).isNotBlank();
                assertThat(dto.getCulturalPractices()).isNotBlank();
                assertThat(dto.getMonitoringGuidance()).isNotBlank();
                assertThat(dto.getSource()).isNotNull();
                assertThat(dto.getSource().getOrganization()).contains("Solapur");
                assertThat(dto.getReviewStatus()).isEqualTo("verified");
            }
        }
    }

    @Test
    @DisplayName("Should handle uncertain diagnosis fallback without empty fields in English and Marathi")
    void testUncertainFallbackCompleteness() {
        for (String lang : Arrays.asList("en", "mr")) {
            AdvisoryResponseDto dto = advisoryService.getAdvisory("uncertain", lang);
            assertThat(dto).isNotNull();
            assertThat(dto.getDiseaseId()).isEqualTo("uncertain");
            assertThat(dto.getLanguage()).isEqualTo(lang);
            assertThat(dto.getCommonName()).isNotBlank();
            assertThat(dto.getSymptoms()).isNotBlank();
            assertThat(dto.getSymptoms()).doesNotContain("No verified symptom catalog exists");
            assertThat(dto.getPreventiveMeasures()).isNotBlank();
            assertThat(dto.getCulturalPractices()).isNotBlank();
            assertThat(dto.getMonitoringGuidance()).isNotBlank();
            assertThat(dto.getWhenToConsultExpert()).isNotBlank();
            assertThat(dto.getSource().getUrl()).contains("nrcpomegranate.icar.gov.in");
        }
    }

    @Test
    @DisplayName("Should list catalog metadata with supported classes and languages")
    void testGetCatalogInfo() {
        when(advisoryRepository.count()).thenReturn(10L);

        Map<String, Object> info = advisoryService.getCatalogInfo();
        assertThat(info).containsKey("supported_classes");
        assertThat(info).containsKey("supported_languages");
        assertThat(info.get("total_catalog_entries")).isEqualTo(10L);
    }
}
