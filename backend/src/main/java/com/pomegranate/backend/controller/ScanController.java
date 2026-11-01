package com.pomegranate.backend.controller;

import com.pomegranate.backend.dto.response.ScanResponseDto;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.security.CustomUserDetailsService;
import com.pomegranate.backend.service.ScanService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.pomegranate.backend.service.PdfReportService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/scans")
public class ScanController {

    private final ScanService scanService;
    private final CustomUserDetailsService userDetailsService;
    private final PdfReportService pdfReportService;

    public ScanController(
            ScanService scanService,
            CustomUserDetailsService userDetailsService,
            PdfReportService pdfReportService) {
        this.scanService = scanService;
        this.userDetailsService = userDetailsService;
        this.pdfReportService = pdfReportService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ScanResponseDto> uploadScan(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "organ", defaultValue = "FRUIT") String organ,
            @RequestParam(value = "plot_id", required = false) String plotId,
            @RequestParam(value = "latitude", required = false) Double latitude,
            @RequestParam(value = "longitude", required = false) Double longitude,
            @RequestParam(value = "lang", defaultValue = "en") String lang,
            Authentication authentication,
            HttpServletRequest request) {

        String username = authentication.getName();
        String requestId = request.getHeader("X-Request-ID");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        ScanResponseDto response = scanService.processScan(
                file, username, organ, plotId, latitude, longitude, lang, requestId
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ScanResponseDto>> getScans(
            @RequestParam(value = "all", defaultValue = "false") boolean all,
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication) {

        String username = authentication.getName();
        if (all) {
            return ResponseEntity.ok(scanService.getUserScans(username));
        }
        Page<ScanResponseDto> paged = scanService.getUserScansPaged(username, pageable);
        return ResponseEntity.ok(paged.getContent());
    }

    @GetMapping("/{scanId}")
    public ResponseEntity<ScanResponseDto> getScanById(
            @PathVariable("scanId") Long scanId,
            Authentication authentication) {

        String username = authentication.getName();
        User user = userDetailsService.getUserEntity(username);
        ScanResponseDto scan = scanService.getScanById(scanId, username, user.getRole());
        return ResponseEntity.ok(scan);
    }

    @DeleteMapping("/{scanId}")
    public ResponseEntity<Void> deleteScan(
            @PathVariable("scanId") Long scanId,
            Authentication authentication) {

        String username = authentication.getName();
        User user = userDetailsService.getUserEntity(username);
        scanService.deleteScan(scanId, username, user.getRole());
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/{scanId}/report", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable("scanId") Long scanId,
            @RequestParam(value = "lang", defaultValue = "en") String lang,
            Authentication authentication) {

        String username = authentication.getName();
        User user = userDetailsService.getUserEntity(username);
        byte[] pdfBytes = pdfReportService.generateDiagnosticReport(scanId, lang, username, user.getRole());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        String filename = "pomegranate_health_bulletin_" + scanId + "_" + lang.toLowerCase() + ".pdf";
        headers.setContentDisposition(ContentDisposition.inline().filename(filename).build());
        headers.setContentLength(pdfBytes.length);

        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @GetMapping(value = "/{scanId}/image")
    public ResponseEntity<byte[]> getScanImage(
            @PathVariable("scanId") Long scanId,
            Authentication authentication) {

        String username = authentication.getName();
        User user = userDetailsService.getUserEntity(username);
        com.pomegranate.backend.entity.Scan scan = scanService.getScanEntity(scanId, username, user.getRole());

        if (scan.getImagePath() == null) {
            return ResponseEntity.notFound().build();
        }

        java.io.File file = new java.io.File(scan.getImagePath());
        if (!file.exists() || !file.canRead()) {
            return ResponseEntity.notFound().build();
        }

        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
            String contentType = java.nio.file.Files.probeContentType(file.toPath());
            if (contentType == null) {
                contentType = MediaType.IMAGE_JPEG_VALUE;
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(bytes);
        } catch (java.io.IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping(value = "/{scanId}/explain")
    public ResponseEntity<com.pomegranate.backend.client.ai.dto.AiExplainResponse> getScanExplanation(
            @PathVariable("scanId") Long scanId,
            @RequestParam(value = "target_class", required = false) String targetClass,
            Authentication authentication) {

        String username = authentication.getName();
        User user = userDetailsService.getUserEntity(username);
        com.pomegranate.backend.client.ai.dto.AiExplainResponse explanation =
                scanService.getScanExplanation(scanId, username, user.getRole(), targetClass);
        return ResponseEntity.ok(explanation);
    }
}
