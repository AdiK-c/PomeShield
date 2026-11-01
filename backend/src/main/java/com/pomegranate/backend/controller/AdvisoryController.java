package com.pomegranate.backend.controller;

import com.pomegranate.backend.dto.response.AdvisoryResponseDto;
import com.pomegranate.backend.service.AdvisoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/advisory")
public class AdvisoryController {

    private final AdvisoryService advisoryService;

    public AdvisoryController(AdvisoryService advisoryService) {
        this.advisoryService = advisoryService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getCatalog() {
        return ResponseEntity.ok(advisoryService.getCatalogInfo());
    }

    @GetMapping("/{diseaseClass}")
    public ResponseEntity<AdvisoryResponseDto> getAdvisory(
            @PathVariable("diseaseClass") String diseaseClass,
            @RequestParam(value = "lang", defaultValue = "en") String lang) {
        AdvisoryResponseDto advisory = advisoryService.getAdvisory(diseaseClass, lang);
        return ResponseEntity.ok(advisory);
    }
}
