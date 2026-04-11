package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportTemplateUsageRequest;
import com.team33.financetracker.reporting.model.ReportTemplateUsage;
import com.team33.financetracker.reporting.service.ReportTemplateUsageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/report-template-usages")
public class ReportTemplateUsageController {

    private final ReportTemplateUsageService reportTemplateUsageService;

    public ReportTemplateUsageController(ReportTemplateUsageService reportTemplateUsageService) {
        this.reportTemplateUsageService = reportTemplateUsageService;
    }

    @GetMapping
    public List<ReportTemplateUsage> getAllUsages() { return reportTemplateUsageService.getAllUsages(); }

    @GetMapping("/{id}")
    public ResponseEntity<ReportTemplateUsage> getUsageById(@PathVariable Long id) {
        Optional<ReportTemplateUsage> usage = reportTemplateUsageService.getUsageById(id);
        return usage.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ReportTemplateUsage> createUsage(@RequestBody ReportTemplateUsageRequest request) {
        return new ResponseEntity<>(reportTemplateUsageService.createUsage(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReportTemplateUsage> updateUsage(@PathVariable Long id, @RequestBody ReportTemplateUsageRequest request) {
        ReportTemplateUsage updatedUsage = reportTemplateUsageService.updateUsage(id, request);
        if (updatedUsage != null) {
            return ResponseEntity.ok(updatedUsage);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUsage(@PathVariable Long id) {
        Optional<ReportTemplateUsage> usage = reportTemplateUsageService.getUsageById(id);
        if (usage.isPresent()) {
            reportTemplateUsageService.deleteUsage(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}