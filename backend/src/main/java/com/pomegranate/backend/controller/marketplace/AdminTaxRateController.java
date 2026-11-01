package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.StatutoryTaxRate;
import com.pomegranate.backend.entity.marketplace.TaxApprovalStatus;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.StatutoryTaxRateRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/tax-rates")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTaxRateController {

    private final StatutoryTaxRateRepository taxRateRepository;
    private final UserRepository userRepository;

    public AdminTaxRateController(StatutoryTaxRateRepository taxRateRepository, UserRepository userRepository) {
        this.taxRateRepository = taxRateRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<StatutoryTaxRate>> getAllTaxRates() {
        return ResponseEntity.ok(taxRateRepository.findAll());
    }

    @PostMapping
    public ResponseEntity<StatutoryTaxRate> createTaxRate(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        StatutoryTaxRate rate = new StatutoryTaxRate();
        rate.setHsnCode((String) body.get("hsnCode"));
        rate.setJurisdictionCode((String) body.get("jurisdictionCode"));
        rate.setCgstRate(new BigDecimal(body.get("cgstRate").toString()));
        rate.setSgstRate(new BigDecimal(body.get("sgstRate").toString()));
        rate.setIgstRate(new BigDecimal(body.get("igstRate").toString()));
        rate.setValidFrom(body.containsKey("validFrom") ? LocalDate.parse((String) body.get("validFrom")) : LocalDate.now());
        rate.setValidTo(body.containsKey("validTo") ? LocalDate.parse((String) body.get("validTo")) : LocalDate.now().plusYears(1));
        rate.setValidationSource((String) body.getOrDefault("validationSource", "Statutory Agricultural Schedule"));

        User admin = userRepository.findByUsername(authentication.getName()).orElse(null);
        rate.setApprovedByUser(admin);
        rate.setApprovedAt(Instant.now());
        rate.setApprovalStatus(TaxApprovalStatus.ACTIVE);

        StatutoryTaxRate saved = taxRateRepository.save(rate);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<StatutoryTaxRate> updateTaxRateStatus(
            @PathVariable("id") Long id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        StatutoryTaxRate rate = taxRateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Statutory tax rate not found: " + id));

        String statusStr = body.getOrDefault("status", "ACTIVE");
        TaxApprovalStatus status = TaxApprovalStatus.valueOf(statusStr.toUpperCase());
        rate.setApprovalStatus(status);

        if (status == TaxApprovalStatus.ACTIVE) {
            User admin = userRepository.findByUsername(authentication.getName()).orElse(null);
            rate.setApprovedByUser(admin);
            rate.setApprovedAt(Instant.now());
        }

        StatutoryTaxRate saved = taxRateRepository.save(rate);
        return ResponseEntity.ok(saved);
    }
}
