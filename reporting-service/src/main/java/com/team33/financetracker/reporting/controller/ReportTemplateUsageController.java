package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.dto.ReportTemplateUsageRequest;
import com.team33.financetracker.reporting.dto.TemplateUsageDto;
import com.team33.financetracker.reporting.model.ReportTemplateUsage;
import com.team33.financetracker.reporting.service.ReportTemplateUsageService;
import com.team33.financetracker.reporting.service.TemplateUsageReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/report-template-usages")
public class ReportTemplateUsageController {

    private final ReportTemplateUsageService reportTemplateUsageService;
    private final TemplateUsageReportService templateUsageReportService;

    public ReportTemplateUsageController(ReportTemplateUsageService reportTemplateUsageService,
                                         TemplateUsageReportService templateUsageReportService) {
        this.reportTemplateUsageService = reportTemplateUsageService;
        this.templateUsageReportService = templateUsageReportService;
    }

    @GetMapping
    public List<ReportTemplateUsage> getAllUsages() {
        return reportTemplateUsageService.getAllUsages();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReportTemplateUsage> getUsageById(@PathVariable Long id) {
        Optional<ReportTemplateUsage> usage = reportTemplateUsageService.getUsageById(id);

        if (usage.isPresent()) {
            return ResponseEntity.ok(usage.get());
        }

        return ResponseEntity.notFound().build();
    }

    @PostMapping
    public ResponseEntity<ReportTemplateUsage> createUsage(@RequestBody ReportTemplateUsageRequest request) {
        ReportTemplateUsage createdUsage = reportTemplateUsageService.createUsage(request);
        return new ResponseEntity<>(createdUsage, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReportTemplateUsage> updateUsage(
            @PathVariable Long id,
            @RequestBody ReportTemplateUsageRequest request
    ) {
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

    @PostMapping("/apply")
    public ResponseEntity<ReportDetailsDto> applyTemplateToReport(
            @RequestParam Long reportId,
            @RequestParam Long templateId
    ) {
        ReportDetailsDto reportDetails = reportTemplateUsageService.applyTemplateToReport(reportId, templateId);
        return ResponseEntity.ok(reportDetails);
    }

    @GetMapping("/top-used")
    public List<TemplateUsageDto> getTopUsedTemplates(@RequestParam(defaultValue = "5") int limit) {
        return templateUsageReportService.getTopUsedTemplates(limit);
    }
}