package com.pomegranate.backend.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.pomegranate.backend.dto.response.AdvisoryResponseDto;
import com.pomegranate.backend.entity.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.exception.UnauthorizedException;
import com.pomegranate.backend.repository.ExpertReviewRepository;
import com.pomegranate.backend.repository.ScanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class PdfReportService {

    private static final Logger log = LoggerFactory.getLogger(PdfReportService.class);

    private final ScanRepository scanRepository;
    private final AdvisoryService advisoryService;
    private final ExpertReviewRepository expertReviewRepository;

    private static final Color PRIMARY_GREEN = new Color(30, 86, 49);
    private static final Color DARK_SLATE = new Color(44, 62, 80);
    private static final Color ACCENT_GREEN = new Color(39, 174, 96);
    private static final Color WARNING_AMBER = new Color(211, 84, 0);
    private static final Color BG_LIGHT_GREEN = new Color(234, 250, 241);
    private static final Color BG_LIGHT_AMBER = new Color(254, 249, 231);
    private static final Color BG_LIGHT_GRAY = new Color(248, 249, 250);
    private static final Color BORDER_GRAY = new Color(208, 211, 212);

    private BaseFont dejavuRegular;
    private BaseFont dejavuBold;

    public PdfReportService(
            ScanRepository scanRepository,
            AdvisoryService advisoryService,
            ExpertReviewRepository expertReviewRepository) {
        this.scanRepository = scanRepository;
        this.advisoryService = advisoryService;
        this.expertReviewRepository = expertReviewRepository;
        initFonts();
    }

    private void initFonts() {
        try {
            InputStream regularStream = getClass().getResourceAsStream("/fonts/mangal.ttf");
            if (regularStream != null) {
                byte[] regularBytes = regularStream.readAllBytes();
                this.dejavuRegular = BaseFont.createFont("mangal.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, regularBytes, null);
            }
            InputStream boldStream = getClass().getResourceAsStream("/fonts/mangalb.ttf");
            if (boldStream != null) {
                byte[] boldBytes = boldStream.readAllBytes();
                this.dejavuBold = BaseFont.createFont("mangalb.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, boldBytes, null);
            } else if (this.dejavuRegular != null) {
                this.dejavuBold = this.dejavuRegular;
            }
        } catch (Exception ex) {
            log.warn("Devanagari font initialization from classpath failed: {}. Falling back to Helvetica.", ex.getMessage());
        }

        if (this.dejavuRegular == null) {
            try {
                this.dejavuRegular = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
                this.dejavuBold = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
            } catch (Exception e) {
                log.error("Failed to initialize fallback Helvetica font", e);
            }
        }
    }

    @Transactional(readOnly = true)
    public byte[] generateDiagnosticReport(Long scanId, String language, String requestingUsername, Role requestingUserRole) {
        String lang = (language != null) ? language.trim().toLowerCase(Locale.ROOT) : "en";
        if (!"en".equals(lang) && !"mr".equals(lang)) {
            throw new BadRequestException("Unsupported report language: '" + language + "'. Supported: 'en', 'mr'");
        }

        Scan scan = scanRepository.findByIdWithDetails(scanId)
                .orElseThrow(() -> new ResourceNotFoundException("Scan record not found with id: " + scanId));

        if (requestingUserRole != Role.ROLE_ADMIN && requestingUserRole != Role.ROLE_EXPERT) {
            if (!scan.getUser().getUsername().equals(requestingUsername)) {
                throw new UnauthorizedException("Access denied: You do not have permission to view or download reports for this scan");
            }
        }

        Prediction pred = scan.getPrediction();
        String diseaseKey = (pred != null && pred.getFinalDiagnosis() != null) ? pred.getFinalDiagnosis() : "healthy";
        AdvisoryResponseDto advisory = advisoryService.getAdvisory(diseaseKey, lang);

        List<ExpertReview> reviews = expertReviewRepository.findLatestByScanId(scanId);
        ExpertReview expertReview = (reviews != null && !reviews.isEmpty()) ? reviews.get(0) : null;

        return renderPdf(scan, advisory, expertReview, lang);
    }

    private byte[] renderPdf(Scan scan, AdvisoryResponseDto advisory, ExpertReview expertReview, String lang) {
        boolean isMr = "mr".equals(lang);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);

        try {
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            writer.setPdfVersion(PdfWriter.PDF_VERSION_1_7);

            // Add Header/Footer page numbering event
            writer.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter writer, Document document) {
                    PdfPTable footer = new PdfPTable(1);
                    footer.setTotalWidth(document.right() - document.left());
                    Font footerFont = new Font(dejavuRegular, 8, Font.NORMAL, Color.GRAY);
                    String footerText = isMr
                            ? "भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) मार्गदर्शनावर आधारित | पृष्ठ " + writer.getPageNumber()
                            : "Grounded in ICAR - National Research Centre on Pomegranate (Solapur) Guidelines | Page " + writer.getPageNumber();
                    PdfPCell cell = new PdfPCell(new Phrase(footerText, footerFont));
                    cell.setBorder(Rectangle.NO_BORDER);
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    footer.addCell(cell);
                    footer.writeSelectedRows(0, -1, document.left(), document.bottom() - 10, writer.getDirectContent());
                }
            });

            document.open();

            Font fontTitle = new Font(dejavuBold, 16, Font.BOLD, PRIMARY_GREEN);
            Font fontSubtitle = new Font(dejavuRegular, 9, Font.NORMAL, DARK_SLATE);
            Font fontSectionHeader = new Font(dejavuBold, 12, Font.BOLD, PRIMARY_GREEN);
            Font fontBold = new Font(dejavuBold, 9, Font.BOLD, DARK_SLATE);
            Font fontRegular = new Font(dejavuRegular, 9, Font.NORMAL, Color.BLACK);
            Font fontSmall = new Font(dejavuRegular, 8, Font.NORMAL, DARK_SLATE);
            Font fontDisclaimer = new Font(dejavuRegular, 8, Font.ITALIC, new Color(100, 30, 22));

            // 1. BANNER & HEADER
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{65, 35});

            String titleText = isMr ? "डाळिंब पीक रोग निदान व आरोग्य पत्रिका" : "Pomegranate Crop Diagnostic Health Bulletin";
            String subText = isMr ? "संगणकीय कृषी निर्णय सहाय्यक प्रणाली (भा.कृ.अनु.प. - एनआरसीपी सोलापूर)" : "Intelligent Agricultural Decision-Support System (ICAR-NRCP Grounded)";

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.addElement(new Paragraph(titleText, fontTitle));
            titleCell.addElement(new Paragraph(subText, fontSubtitle));
            headerTable.addCell(titleCell);

            PdfPCell metaCell = new PdfPCell();
            metaCell.setBorder(Rectangle.BOX);
            metaCell.setBorderColor(BORDER_GRAY);
            metaCell.setBackgroundColor(BG_LIGHT_GRAY);
            metaCell.setPadding(6);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm").withZone(ZoneId.systemDefault());
            String dateStr = (scan.getScannedAt() != null) ? formatter.format(scan.getScannedAt()) : "N/A";

            metaCell.addElement(new Paragraph((isMr ? "तपासणी आयडी: #" : "Scan ID: #") + scan.getId(), fontBold));
            metaCell.addElement(new Paragraph((isMr ? "दिनांक: " : "Date: ") + dateStr, fontSmall));
            metaCell.addElement(new Paragraph((isMr ? "भाषा: " : "Language: ") + (isMr ? "मराठी (mr)" : "English (en)"), fontSmall));
            metaCell.addElement(new Paragraph((isMr ? "प्लॉट: " : "Plot: ") + (scan.getPlotIdentifier() != null ? scan.getPlotIdentifier() : "N/A"), fontSmall));
            metaCell.addElement(new Paragraph((isMr ? "भाग: " : "Organ: ") + scan.getOrganType(), fontSmall));
            headerTable.addCell(metaCell);

            document.add(headerTable);
            document.add(new Paragraph(" "));

            // 2. DIAGNOSTIC SUMMARY
            Prediction pred = scan.getPrediction();
            boolean agreed = (pred != null && Boolean.TRUE.equals(pred.getClassifiersAgreed()));
            boolean isUncertain = (pred != null && Boolean.TRUE.equals(pred.getIsUncertain()));

            PdfPTable diagTable = new PdfPTable(1);
            diagTable.setWidthPercentage(100);
            PdfPCell diagCell = new PdfPCell();
            diagCell.setBackgroundColor(isUncertain ? BG_LIGHT_AMBER : BG_LIGHT_GREEN);
            diagCell.setBorderColor(isUncertain ? WARNING_AMBER : ACCENT_GREEN);
            diagCell.setBorderWidth(1.5f);
            diagCell.setPadding(10);

            String diagHeader = isMr ? "प्राथमिक रोग निदान निकाल" : "Primary Diagnostic Assessment";
            diagCell.addElement(new Paragraph(diagHeader, fontSectionHeader));

            String finalDiagnosis = (pred != null && pred.getFinalDiagnosis() != null) ? pred.getFinalDiagnosis() : "uncertain";
            String diseaseName = (advisory != null && advisory.getCommonName() != null) ? advisory.getCommonName() : finalDiagnosis;

            Paragraph pDiag = new Paragraph();
            pDiag.add(new Chunk((isMr ? "निदान: " : "Diagnosis: "), fontBold));
            Font fontBigDiagnosis = new Font(dejavuBold, 13, Font.BOLD, isUncertain ? WARNING_AMBER : PRIMARY_GREEN);
            pDiag.add(new Chunk(diseaseName, fontBigDiagnosis));
            diagCell.addElement(pDiag);

            String statusLabel = isUncertain
                    ? (isMr ? "असुरक्षित निदान — कृषी तज्ज्ञ पुनरावलोकन आवश्यक" : "REVIEW REQUIRED — Models Disagreed / High Uncertainty")
                    : (isMr ? "स्वीकृत निदान — दोन्ही मॉडेल्सचे एकमत" : "ACCEPTED — Models In Concordance");
            diagCell.addElement(new Paragraph((isMr ? "निर्णय स्थिती: " : "Decision Status: ") + statusLabel, fontBold));

            // Dual model metrics breakdown
            PdfPTable modelsTable = new PdfPTable(2);
            modelsTable.setWidthPercentage(100);
            modelsTable.setSpacingBefore(6);

            PdfPCell xgbCell = new PdfPCell();
            xgbCell.setBorder(Rectangle.NO_BORDER);
            xgbCell.addElement(new Paragraph(isMr ? "मॉडेल १: XGBoost क्लासिफायर" : "Model A: XGBoost Classifier", fontBold));
            String xgbClass = (pred != null && pred.getXgbPredictedClass() != null) ? pred.getXgbPredictedClass() : "N/A";
            double xgbConf = (pred != null && pred.getXgbConfidence() != null) ? (pred.getXgbConfidence() * 100.0) : 0.0;
            xgbCell.addElement(new Paragraph((isMr ? "अंदाजित वर्ग: " : "Predicted Class: ") + xgbClass, fontRegular));
            xgbCell.addElement(new Paragraph((isMr ? "संभाव्यता: " : "Calibrated Probability: ") + String.format(Locale.ROOT, "%.1f%%", xgbConf), fontRegular));
            modelsTable.addCell(xgbCell);

            PdfPCell ridgeCell = new PdfPCell();
            ridgeCell.setBorder(Rectangle.NO_BORDER);
            ridgeCell.addElement(new Paragraph(isMr ? "मॉडेल २: Ridge क्लासिफायर" : "Model B: Ridge Classifier", fontBold));
            String ridgeClass = (pred != null && pred.getRidgePredictedClass() != null) ? pred.getRidgePredictedClass() : "N/A";
            double ridgeMargin = (pred != null && pred.getRidgeConfidence() != null) ? pred.getRidgeConfidence() : 0.0;
            ridgeCell.addElement(new Paragraph((isMr ? "अंदाजित वर्ग: " : "Predicted Class: ") + ridgeClass, fontRegular));
            ridgeCell.addElement(new Paragraph((isMr ? "निर्णय मार्जिन: " : "Decision Margin: ") + String.format(Locale.ROOT, "%.2f", ridgeMargin) +
                    (isMr ? " (रेषीय मार्जिन गुणांक, ही संभाव्यता नाही)" : " (linear margin, not a probability)"), fontRegular));
            modelsTable.addCell(ridgeCell);

            diagCell.addElement(modelsTable);

            if (isUncertain && pred != null && pred.getUncertaintyReason() != null) {
                diagCell.addElement(new Paragraph(" "));
                diagCell.addElement(new Paragraph((isMr ? "असुरक्षिततेचे कारण: " : "Uncertainty Reason: ") + pred.getUncertaintyReason(), fontSmall));
            }

            diagTable.addCell(diagCell);
            document.add(diagTable);
            document.add(new Paragraph(" "));

            // 3. SUBMITTED SAMPLE IMAGE & GRAD-CAM EXPLANATION
            PdfPTable imgTable = new PdfPTable(2);
            imgTable.setWidthPercentage(100);
            imgTable.setWidths(new float[]{50, 50});

            PdfPCell sampleImgCell = new PdfPCell();
            sampleImgCell.setBorder(Rectangle.BOX);
            sampleImgCell.setBorderColor(BORDER_GRAY);
            sampleImgCell.setPadding(6);
            sampleImgCell.addElement(new Paragraph(isMr ? "तपासलेला नमुना" : "Submitted Sample Image", fontBold));

            boolean imageLoaded = false;
            if (scan.getImagePath() != null) {
                File imgFile = new File(scan.getImagePath());
                if (imgFile.exists() && imgFile.canRead()) {
                    try {
                        Image img = Image.getInstance(imgFile.getAbsolutePath());
                        img.scaleToFit(200, 150);
                        img.setAlignment(Element.ALIGN_CENTER);
                        sampleImgCell.addElement(img);
                        imageLoaded = true;
                    } catch (Exception ex) {
                        log.warn("Could not render image in PDF: {}", ex.getMessage());
                    }
                }
            }
            if (!imageLoaded) {
                Paragraph pMissing = new Paragraph(isMr ? "[ सुरक्षित फोटो संग्रहण: उपलब्ध / डिस्क सुरक्षितता ]" : "[ Stored securely in protected storage vault ]", fontSmall);
                pMissing.setAlignment(Element.ALIGN_CENTER);
                sampleImgCell.addElement(pMissing);
            }
            imgTable.addCell(sampleImgCell);

            PdfPCell xaiCell = new PdfPCell();
            xaiCell.setBorder(Rectangle.BOX);
            xaiCell.setBorderColor(BORDER_GRAY);
            xaiCell.setPadding(6);
            xaiCell.addElement(new Paragraph(isMr ? "एआय स्पष्टीकरण (Grad-CAM)" : "Explainable AI (Grad-CAM Saliency)", fontBold));
            String xaiText = isMr
                    ? "ग्रॅड-कॅम (Grad-CAM) तंत्रज्ञानाद्वारे न्यूरल नेटवर्कचे दृश्यात्मक लक्ष केंद्रित झालेले भाग तपासले जातात. हे वैशिष्ट्य केवळ विश्लेषणात्मक सहाय्य करते आणि जैविक पुराव्याचा पर्याय नाही."
                    : "Grad-CAM visual saliency highlights image regions that most strongly activated MobileNetV2 'out_relu' convolutional filters. Heatmaps indicate statistical focus areas, not microscopic pathogens.";
            xaiCell.addElement(new Paragraph(xaiText, fontSmall));

            String limitationNotice = isMr
                    ? "महत्त्वाची मर्यादा: प्राथमिक तपासणी नमुन्यावर आधारित (२० छायाचित्रांचा संच)."
                    : "Evaluation Caveat: Model evaluated on real-farm baseline dataset.";
            xaiCell.addElement(new Paragraph(limitationNotice, fontSmall));
            imgTable.addCell(xaiCell);

            document.add(imgTable);
            document.add(new Paragraph(" "));

            // 4. DISEASE SYMPTOMS & AGRONOMIC ADVISORY
            if (advisory != null) {
                PdfPTable advTable = new PdfPTable(1);
                advTable.setWidthPercentage(100);
                PdfPCell advCell = new PdfPCell();
                advCell.setBorder(Rectangle.BOX);
                advCell.setBorderColor(PRIMARY_GREEN);
                advCell.setPadding(8);

                advCell.addElement(new Paragraph(isMr ? "रोग लक्षणे आणि एकात्मिक व्यवस्थापन (भा.कृ.अनु.प. - एनआरसीपी मार्गदर्शक)"
                        : "Disease Symptoms & Integrated Management (ICAR-NRCP Guidelines)", fontSectionHeader));
                advCell.addElement(new Paragraph(" "));

                if (advisory.getSymptoms() != null) {
                    advCell.addElement(new Paragraph((isMr ? "• प्रमुख लक्षणे: " : "• Observable Symptoms: ") + advisory.getSymptoms(), fontRegular));
                }
                if (advisory.getPreventiveMeasures() != null) {
                    advCell.addElement(new Paragraph((isMr ? "• प्रतिबंधात्मक उपाय: " : "• Preventive Measures: ") + advisory.getPreventiveMeasures(), fontRegular));
                }
                if (advisory.getCulturalPractices() != null) {
                    advCell.addElement(new Paragraph((isMr ? "• मशागतीचे उपाय: " : "• Cultural Practices: ") + advisory.getCulturalPractices(), fontRegular));
                }
                if (advisory.getManagementGuidance() != null) {
                    advCell.addElement(new Paragraph((isMr ? "• व्यवस्थापन मार्गदर्शन: " : "• Management Guidance: ") + advisory.getManagementGuidance(), fontRegular));
                }
                if (advisory.getMonitoringGuidance() != null && !advisory.getMonitoringGuidance().equals(advisory.getManagementGuidance())) {
                    advCell.addElement(new Paragraph((isMr ? "• क्षेत्रीय पाहणी मार्गदर्शन: " : "• Field Monitoring Guidance: ") + advisory.getMonitoringGuidance(), fontRegular));
                }
                if (advisory.getWhenToConsultExpert() != null) {
                    advCell.addElement(new Paragraph((isMr ? "• तज्ज्ञ सल्ला कधी घ्यावा: " : "• When to Consult Expert: ") + advisory.getWhenToConsultExpert(), fontRegular));
                }

                advTable.addCell(advCell);
                document.add(advTable);
                document.add(new Paragraph(" "));
            }

            // 5. SEVERITY ASSESSMENT
            PdfPTable sevTable = new PdfPTable(1);
            sevTable.setWidthPercentage(100);
            PdfPCell sevCell = new PdfPCell();
            sevCell.setBorder(Rectangle.BOX);
            sevCell.setBorderColor(BORDER_GRAY);
            sevCell.setBackgroundColor(BG_LIGHT_GRAY);
            sevCell.setPadding(6);

            sevCell.addElement(new Paragraph(isMr ? "रोग तीव्रता मापन (Severity Assessment)" : "Disease Severity Assessment", fontBold));

            SeverityResult sevRes = scan.getSeverityResult();
            boolean isManualEstimate = sevRes != null && sevRes.getNotes() != null && sevRes.getNotes().contains("MANUAL_EXPERT_ESTIMATE");

            if (isManualEstimate) {
                String manualText = isMr
                        ? String.format(Locale.ROOT, "तज्ज्ञ प्रत्यक्ष अंदाज: श्रेणी %s (~%.1f%% बाधित क्षेत्र). प्रत्यक्ष कृषी तज्ज्ञांच्या निरीक्षणावर आधारित (स्वयंचलित पिक्सेल मास्क नाही).",
                                sevRes.getSeverityGrade(), sevRes.getAffectedPercentage())
                        : String.format(Locale.ROOT, "Manual Agronomist Estimate: Grade %s (~%.1f%% visible lesion area). Recorded via expert visual inspection; does not infer disease identity.",
                                sevRes.getSeverityGrade(), sevRes.getAffectedPercentage());
                sevCell.addElement(new Paragraph(manualText, fontRegular));
                if (sevRes.getNotes() != null) {
                    sevCell.addElement(new Paragraph((isMr ? "तपशील: " : "Audit Trail: ") + sevRes.getNotes(), fontSmall));
                }
            } else {
                String sevText = isMr
                        ? "स्वयंचलित रोग तीव्रता मापन सध्या अनुपलब्ध (SEVERITY_UNAVAILABLE) आहे. ही प्रणाली वैज्ञानिक सत्यतेचे काटेकोर पालन करते; पिक्सेल-पातळीवरील प्रमाणित डेटासेट उपलब्ध होईपर्यंत खोटे टक्केवारी आकडे तयार केले जात नाहीत."
                        : "Automated lesion severity measurement is currently UNAVAILABLE (SEVERITY_UNAVAILABLE). In accordance with scientific integrity, the system refuses to fabricate necrosis percentages from classifier confidence until verified pixel-level polygon masks are curated.";
                sevCell.addElement(new Paragraph(sevText, fontSmall));
            }
            sevTable.addCell(sevCell);
            document.add(sevTable);
            document.add(new Paragraph(" "));

            // 6. EXPERT AGRONOMIST REVIEW
            PdfPTable revTable = new PdfPTable(1);
            revTable.setWidthPercentage(100);
            PdfPCell revCell = new PdfPCell();
            revCell.setBorder(Rectangle.BOX);
            revCell.setBorderColor(BORDER_GRAY);
            revCell.setPadding(6);

            revCell.addElement(new Paragraph(isMr ? "कृषी तज्ज्ञ पुनरावलोकन (Human-in-the-Loop Review)" : "Expert Agronomist Review (Human-in-the-Loop)", fontBold));

            if (expertReview != null) {
                String reviewerName = (expertReview.getExpertUser() != null) ? expertReview.getExpertUser().getFullName() : "Agronomist";
                String revStatus = expertReview.getReviewStatus().name();
                String verifiedClass = expertReview.getVerifiedDiseaseClass();
                String comments = expertReview.getExpertComments() != null ? expertReview.getExpertComments() : "None";

                revCell.addElement(new Paragraph((isMr ? "तज्ज्ञ: " : "Reviewer: ") + reviewerName + " | " +
                        (isMr ? "स्थिती: " : "Status: ") + revStatus + " | " +
                        (isMr ? "प्रमाणित रोग: " : "Verified Diagnosis: ") + verifiedClass, fontRegular));
                revCell.addElement(new Paragraph((isMr ? "तज्ज्ञांचे शेरे: " : "Field Notes: ") + comments, fontSmall));
            } else {
                String noRevText = isMr
                        ? "या तपासणीसाठी अद्याप कृषी तज्ज्ञांचे शेरे नोंदवलेले नाहीत. हे स्वयंचलित निदान प्राथमिक तपासणीसाठी आहे."
                        : "No expert agronomist review has been recorded for this scan yet. Automated prediction serves as a field screening aid.";
                revCell.addElement(new Paragraph(noRevText, fontSmall));
            }
            revTable.addCell(revCell);
            document.add(revTable);
            document.add(new Paragraph(" "));

            // 7. DISCLAIMER & SAFETY MANDATE
            PdfPTable discTable = new PdfPTable(1);
            discTable.setWidthPercentage(100);
            PdfPCell discCell = new PdfPCell();
            discCell.setBackgroundColor(new Color(253, 237, 236));
            discCell.setBorderColor(new Color(231, 76, 60));
            discCell.setPadding(6);

            String safetyTitle = isMr ? "महत्त्वाची सुरक्षा व वैधानिक सूचना:" : "CRITICAL SAFETY MANDATE & LEGAL DISCLAIMER:";
            String safetyText = isMr
                    ? "१. हे निदान संगणकीय कृत्रिम बुद्धिमत्ता (AI) वर आधारित असून ही अंतिम हमी नाही.\n" +
                    "२. ही कोणतीही स्वयंचलित रासायनिक औषध किंवा कीटकनाशक शिफारस नाही. अनधिकृत फवारणीमुळे पिकाचे नुकसान, विषाक्तता व कीटकांमध्ये प्रतिकारशक्ती वाढू शकते.\n" +
                    "३. रासायनिक औषध फवारणीपूर्वी नेहमी राष्ट्रीय डाळिंब संशोधन केंद्र (भा.कृ.अनु.प. - सोलापूर) किंवा जवळच्या कृषी विज्ञान केंद्रातील (KVK) कृषी तज्ज्ञांचा प्रत्यक्ष सल्ला घ्या."
                    : "1. This report is a decision-support screening aid and NOT a guaranteed agronomical diagnosis.\n" +
                    "2. This report strictly DOES NOT prescribe chemical fungicides, bactericides, or pesticide dosages. Autonomous chemical spraying risks phytotoxicity and illegal MRL residues.\n" +
                    "3. Always verify uncertain diagnoses with an authorized ICAR-NRCP extension specialist or local Krishi Vigyan Kendra (KVK) agronomist before initiating chemical interventions.";

            discCell.addElement(new Paragraph(safetyTitle, new Font(dejavuBold, 8, Font.BOLD, new Color(146, 43, 33))));
            discCell.addElement(new Paragraph(safetyText, fontDisclaimer));
            discTable.addCell(discCell);
            document.add(discTable);
            document.add(new Paragraph(" "));

            // 8. OFFICIAL SOURCES & CITATIONS
            if (advisory != null && advisory.getSource() != null) {
                Paragraph pSource = new Paragraph();
                pSource.add(new Chunk(isMr ? "अधिकृत संदर्भ: " : "Authoritative Reference: ", fontBold));
                pSource.add(new Chunk(advisory.getSource().getOrganization() + " (" + advisory.getSource().getUrl() + ")", fontSmall));
                document.add(pSource);
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            log.error("PDF generation failed for scanId={}, lang={}: {}", scan.getId(), lang, ex.getMessage(), ex);
            throw new RuntimeException("Diagnostic PDF report generation failed: " + ex.getMessage(), ex);
        }
    }
}
