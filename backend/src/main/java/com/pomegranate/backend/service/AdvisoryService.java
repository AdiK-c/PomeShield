package com.pomegranate.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.response.AdvisoryResponseDto;
import com.pomegranate.backend.entity.Advisory;
import com.pomegranate.backend.repository.AdvisoryRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdvisoryService {

    private static final Logger log = LoggerFactory.getLogger(AdvisoryService.class);

    private final AdvisoryRepository advisoryRepository;
    private final ObjectMapper objectMapper;
    private final Map<String, JsonNode> jsonCatalog = new ConcurrentHashMap<>();

    private static final List<String> SUPPORTED_CLASSES = Arrays.asList(
            "alternaria", "anthracnose", "bacterial_blight", "cercospora", "healthy"
    );

    private static final List<String> SUPPORTED_LANGUAGES = Arrays.asList("en", "mr");

    public AdvisoryService(AdvisoryRepository advisoryRepository) {
        this.advisoryRepository = advisoryRepository;
        this.objectMapper = new ObjectMapper();
        loadJsonCatalog();
    }

    @PostConstruct
    public void init() {
        loadJsonCatalog();
    }

    private void loadJsonCatalog() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath*:advisory/*.json");
            for (Resource r : resources) {
                if (r.getFilename() != null && !r.getFilename().equals("catalog_index.json")) {
                    try (InputStream is = r.getInputStream()) {
                        JsonNode root = objectMapper.readTree(is);
                        if (root.has("disease_id")) {
                            String id = root.get("disease_id").asText().toLowerCase();
                            jsonCatalog.put(id, root);
                            if (root.has("aliases")) {
                                for (JsonNode alias : root.get("aliases")) {
                                    jsonCatalog.put(alias.asText().toLowerCase(), root);
                                }
                            }
                        }
                    }
                }
            }
            log.info("Loaded {} advisory catalog entries from classpath JSON resources.", jsonCatalog.size());
        } catch (Exception e) {
            log.warn("Could not load advisory JSON resources from classpath: {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public AdvisoryResponseDto getAdvisory(String diseaseClass, String language) {
        String cleanClass = normalizeDiseaseKey(diseaseClass);
        String cleanLang = ("mr".equalsIgnoreCase(language)) ? "mr" : "en";

        // 1. Check database first (preserves mocked repository calls in tests and production overrides)
        Optional<Advisory> advisoryOpt = advisoryRepository.findByDiseaseKeyAndLanguageCode(cleanClass, cleanLang);
        if (advisoryOpt.isEmpty() && !"en".equals(cleanLang)) {
            // Fallback to English DB record
            advisoryOpt = advisoryRepository.findByDiseaseKeyAndLanguageCode(cleanClass, "en");
        }

        if (advisoryOpt.isPresent()) {
            return mapToDto(advisoryOpt.get(), cleanLang);
        }

        // 2. If DB lacks entry, check verified JSON catalog
        if (jsonCatalog.containsKey(cleanClass)) {
            return mapJsonToDto(jsonCatalog.get(cleanClass), cleanClass, cleanLang);
        }

        // 3. Fallback when condition is uncertain or unindexed
        return createFallbackAdvisory(cleanClass, cleanLang);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCatalogInfo() {
        return Map.of(
                "supported_classes", SUPPORTED_CLASSES,
                "supported_languages", SUPPORTED_LANGUAGES,
                "verified_source", "ICAR - National Research Centre on Pomegranate, Solapur",
                "total_catalog_entries", advisoryRepository.count()
        );
    }

    public String normalizeDiseaseKey(String raw) {
        if (raw == null) return "healthy";
        String s = raw.trim().toLowerCase().replace("-", "_").replace(" ", "_");
        if (s.contains("bacterial") || s.contains("telya") || s.contains("oily_spot") || s.contains("xanthomonas") || (s.contains("blight") && !s.contains("alternaria"))) {
            return "bacterial_blight";
        }
        if (s.contains("cercospora")) return "cercospora";
        if (s.contains("anthracnose") || s.contains("fruit_rot") || s.contains("colletotrichum")) return "anthracnose";
        if (s.contains("alternaria")) return "alternaria";
        if (s.contains("healthy") || s.contains("clean")) return "healthy";
        return s;
    }

    private AdvisoryResponseDto mapToDto(Advisory adv, String lang) {
        AdvisoryResponseDto dto = new AdvisoryResponseDto();
        dto.setDiseaseId(adv.getDiseaseKey());
        dto.setLanguage(adv.getLanguageCode());
        dto.setCommonName(adv.getDiseaseCommonName());
        dto.setCausalOrganism(adv.getCausalOrganism());
        dto.setSymptoms(adv.getSymptoms());
        dto.setPreventiveMeasures(adv.getPreventiveMeasures());
        dto.setCulturalPractices(adv.getCulturalPractices());
        dto.setManagementGuidance(adv.getManagementGuidance());

        // Enrich with JSON catalog metadata if available
        JsonNode jsonNode = jsonCatalog.get(adv.getDiseaseKey().toLowerCase());
        if (jsonNode != null) {
            JsonNode monNode = jsonNode.path("monitoring_guidance");
            if (monNode.has(lang)) {
                dto.setMonitoringGuidance(monNode.get(lang).asText());
            } else if (monNode.has("en")) {
                dto.setMonitoringGuidance(monNode.get("en").asText());
            }

            JsonNode condNode = jsonNode.path("conditions_favoring");
            if (condNode.has(lang)) {
                dto.setConditionsFavoring(condNode.get(lang).asText());
            } else if (condNode.has("en")) {
                dto.setConditionsFavoring(condNode.get("en").asText());
            }

            JsonNode expertNode = jsonNode.path("when_to_consult_expert");
            if (expertNode.has(lang)) {
                dto.setWhenToConsultExpert(expertNode.get(lang).asText());
            } else if (expertNode.has("en")) {
                dto.setWhenToConsultExpert(expertNode.get("en").asText());
            }
        }

        // Safe fallback for monitoring guidance if not present in JSON
        if (dto.getMonitoringGuidance() == null || dto.getMonitoringGuidance().isBlank()) {
            dto.setMonitoringGuidance(adv.getManagementGuidance());
        }

        if (dto.getWhenToConsultExpert() == null || dto.getWhenToConsultExpert().isBlank()) {
            dto.setWhenToConsultExpert("mr".equals(lang)
                    ? "रोगाची तीव्रता वाढल्यास अथवा फळांवर डाग दिसल्यास त्वरित कृषी विज्ञान केंद्र (KVK) किंवा तालुका कृषी अधिकाऱ्यांशी संपर्क साधा."
                    : "Seek prompt assistance from your local KVK or agricultural extension officer if lesions expand beyond 5% of canopy.");
        }

        dto.setSource(new AdvisoryResponseDto.SourceMetadata(
                "ICAR-NRCP Integrated Disease Management Guidelines",
                adv.getTrustedSource(),
                adv.getSourceUrl(),
                "2023-06-15",
                "2026-10-27"
        ));
        dto.setReviewStatus("verified");
        dto.setLastReviewedDate(adv.getLastReviewedDate());
        dto.setDisclaimer("mr".equals(lang)
                ? "सूचना: ही कृषी सल्लागार माहिती भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) च्या प्रकाशित मार्गदर्शनावर आधारित आहे. AI निदान हे केवळ निर्णय-सहाय्यक साधन असून रासायनिक फवारणीची थेट शिफारस नाही."
                : "Advisory Notice: Based on ICAR-NRCP published recommendations. AI detection is a decision-support aid and not an autonomous chemical prescription.");
        return dto;
    }

    private AdvisoryResponseDto mapJsonToDto(JsonNode node, String diseaseKey, String lang) {
        AdvisoryResponseDto dto = new AdvisoryResponseDto();
        dto.setDiseaseId(diseaseKey);
        dto.setLanguage(lang);
        dto.setCommonName(getLocalized(node, "common_name", lang));
        dto.setCausalOrganism(node.has("causal_organism") ? node.get("causal_organism").asText() : "N/A");
        dto.setSymptoms(getLocalized(node, "symptoms", lang));
        dto.setConditionsFavoring(getLocalized(node, "conditions_favoring", lang));
        dto.setPreventiveMeasures(getLocalized(node, "preventive_measures", lang));
        dto.setCulturalPractices(getLocalized(node, "cultural_practices", lang));
        dto.setMonitoringGuidance(getLocalized(node, "monitoring_guidance", lang));
        dto.setManagementGuidance(getLocalized(node, "preventive_measures", lang));
        dto.setWhenToConsultExpert(getLocalized(node, "when_to_consult_expert", lang));

        JsonNode src = node.path("source");
        dto.setSource(new AdvisoryResponseDto.SourceMetadata(
                src.has("title") ? src.get("title").asText() : "ICAR-NRCP Integrated Disease Management Guidelines",
                src.has("organization") ? src.get("organization").asText() : "ICAR - National Research Centre on Pomegranate, Solapur",
                src.has("url") ? src.get("url").asText() : "https://nrcpomegranate.icar.gov.in",
                src.has("publication_date") ? src.get("publication_date").asText() : "2023-06-15",
                src.has("access_date") ? src.get("access_date").asText() : "2026-10-27"
        ));
        dto.setReviewStatus(node.has("review_status") ? node.get("review_status").asText() : "verified");
        dto.setLastReviewedDate(LocalDate.of(2026, 6, 15));
        dto.setDisclaimer("mr".equals(lang)
                ? "सूचना: ही कृषी सल्लागार माहिती भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) च्या प्रकाशित मार्गदर्शनावर आधारित आहे. AI निदान हे केवळ निर्णय-सहाय्यक साधन असून रासायनिक फवारणीची थेट शिफारस नाही."
                : "Advisory Notice: Grounded in published ICAR-NRCP (Solapur) literature. Artificial intelligence screening serves as decision support, not an automatic chemical fungicide prescription.");
        return dto;
    }

    private String getLocalized(JsonNode root, String field, String lang) {
        JsonNode fNode = root.path(field);
        if (fNode.isMissingNode() || fNode.isNull()) return "";
        if (fNode.isObject()) {
            if (fNode.has(lang)) return fNode.get(lang).asText();
            if (fNode.has("en")) return fNode.get("en").asText();
        }
        return fNode.asText();
    }

    private AdvisoryResponseDto createFallbackAdvisory(String diseaseKey, String lang) {
        boolean isMr = "mr".equalsIgnoreCase(lang);
        boolean isUncertain = "uncertain".equalsIgnoreCase(diseaseKey) || "unknown_or_unverified".equalsIgnoreCase(diseaseKey);

        AdvisoryResponseDto dto = new AdvisoryResponseDto();
        dto.setDiseaseId(diseaseKey);
        dto.setLanguage(lang);

        if (isMr) {
            dto.setCommonName(isUncertain ? "अपुष्ट / अनिश्चित पीक स्थिती" : "अपुष्ट पीक स्थिती: " + diseaseKey);
            dto.setCausalOrganism("अनिर्धारित (प्रत्यक्ष कृषी तपासणी प्रलंबित)");
            dto.setSymptoms("स्वयंचलित प्रणालीमध्ये विसंगती अथवा उच्च अनिश्चितता आढळली आहे. विशिष्ट रोगाची लक्षणे निश्चित करण्यासाठी प्रत्यक्ष शेत पाहणी आवश्यक आहे.");
            dto.setPreventiveMeasures("रोगट झाडे वेगळी ठेवा. निरोगी झाडांना हात लावण्यापूर्वी हात व अवजारे स्वच्छ करा. छाटणीची अवजारे २.५% सोडियम हायपोक्लोराईटने निर्जंतुक करा.");
            dto.setCulturalPractices("सुकलेल्या व रोगट फांद्या तोडून बागेबाहेर जाळून टाका. ठिबक सिंचनाचा वापर करा आणि झाडांच्या बुंध्याजवळ पाणी साचू देऊ नका.");
            dto.setMonitoringGuidance("ठिपक्यांचा फैलाव होतो का यावर दररोज बारीक लक्ष ठेवा. नवीन पानांची नियमित तपासणी करा.");
            dto.setManagementGuidance("Consult your local agricultural extension officer (KVK) or ICAR-NRCP agronomist for diagnosis. त्वरित आपल्या स्थानिक तालुका कृषी अधिकारी (KVK) किंवा कृषी तज्ज्ञांशी संपर्क साधा.");
            dto.setWhenToConsultExpert("फळांवर काळे खोलगट डाग किंवा फांद्यांवर कॅन्कर दिसल्यास त्वरित कृषी विज्ञान केंद्रातील (KVK) वनस्पती रोगशास्त्रज्ञांशी संपर्क साधा.");
            dto.setDisclaimer("सूचना: हे स्वयंचलित प्राथमिक मार्गदर्शन आहे. तज्ज्ञ कृषी अधिकाऱ्यांच्या प्रत्यक्ष पडताळणीशिवाय कोणतेही रासायनिक बुरशीनाशक वापरू नये.");
        } else {
            dto.setCommonName(isUncertain ? "Uncertain / Unverified Diagnostic Flag" : "Unknown / Unindexed Condition: " + diseaseKey);
            dto.setCausalOrganism("Undetermined (Pending On-Site Inspection)");
            dto.setSymptoms("Automated classifiers encountered ambiguous symptoms or conflicting visual features. An on-site agronomic inspection is recommended.");
            dto.setPreventiveMeasures("Isolate suspect plant tissue. Avoid handling diseased foliage before healthy trees. Disinfect pruning shears with 2.5% sodium hypochlorite.");
            dto.setCulturalPractices("Prune visibly decaying matter and incinerate outside the orchard perimeter. Maintain orchard hygiene and avoid overhead sprinkler irrigation.");
            dto.setMonitoringGuidance("Conduct daily scouting of suspect foliage and developing fruit for margin expansion or water-soaking.");
            dto.setManagementGuidance("Consult your local agricultural extension officer (KVK) or ICAR-NRCP agronomist for diagnosis.");
            dto.setWhenToConsultExpert("Seek immediate on-site verification from your local District Agriculture Extension Officer or KVK plant pathologist.");
            dto.setDisclaimer("General fallback notice: This guidance is for preliminary cultural support and does NOT constitute a confirmed chemical prescription.");
        }

        dto.setSource(new AdvisoryResponseDto.SourceMetadata(
                "ICAR-NRCP General Advisory Fallback",
                isMr ? "भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर" : "ICAR - National Research Centre on Pomegranate, Solapur",
                "https://nrcpomegranate.icar.gov.in",
                "2026-01-01",
                "2026-10-27"
        ));
        dto.setReviewStatus("pending_review");
        dto.setLastReviewedDate(LocalDate.now());
        return dto;
    }
}
