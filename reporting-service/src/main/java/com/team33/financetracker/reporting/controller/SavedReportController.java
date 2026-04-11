package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.dto.TemplateUsageDto;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.service.ReportTemplateUsageService;
import com.team33.financetracker.reporting.service.SavedReportService;
import com.team33.financetracker.reporting.service.TemplateUsageReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/reports")
public class SavedReportController {

    private final SavedReportService savedReportService;
    private final ReportTemplateUsageService reportTemplateUsageService;
    private final TemplateUsageReportService templateUsageReportService;

    public SavedReportController(
            SavedReportService savedReportService,
            ReportTemplateUsageService reportTemplateUsageService,
            TemplateUsageReportService templateUsageReportService
    ) {
        this.savedReportService = savedReportService;
        this.reportTemplateUsageService = reportTemplateUsageService;
        this.templateUsageReportService = templateUsageReportService;
    }

    @GetMapping
    public List<SavedReport> getAllReports() {
        return savedReportService.getAllReports();
    }

    @GetMapping("/{id}")
    public ResponseEntity<SavedReport> getReportById(@PathVariable Long id) {
        Optional<SavedReport> report = savedReportService.getReportById(id);
        if (report.isPresent()) {
            return ResponseEntity.ok(report.get());
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/{id}/details")
    public ReportDetailsDto getReportDetails(@PathVariable Long id) {
        return savedReportService.getReportDetails(id);
    }

    @GetMapping("/templates/top-used")
    public List<TemplateUsageDto> getTopUsedTemplates(@RequestParam int limit) {
        return templateUsageReportService.getTopUsedTemplates(limit);
    }

    @PostMapping
    public ResponseEntity<SavedReport> createReport(@RequestBody SavedReport savedReport) {
        return new ResponseEntity<>(savedReportService.createReport(savedReport), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SavedReport> updateReport(@PathVariable Long id, @RequestBody SavedReport savedReport) {
        SavedReport updatedReport = savedReportService.updateReport(id, savedReport);
        if (updatedReport != null) {
            return ResponseEntity.ok(updatedReport);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReport(@PathVariable Long id) {
        Optional<SavedReport> report = savedReportService.getReportById(id);
        if (report.isPresent()) {
            savedReportService.deleteReport(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/search")
    public List<SavedReport> searchReports(
            @RequestParam ReportType reportType,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return savedReportService.getReportsByTypeAndDateRange(reportType, startDate, endDate);
    }

    @PostMapping("/generate")
    public ResponseEntity<SavedReport> generateReport(@RequestBody GenerateReportRequest request) {
        return new ResponseEntity<>(savedReportService.generateReportForPeriod(request), HttpStatus.CREATED);
    }

    @PostMapping("/{reportId}/templates/{templateId}")
    public ReportDetailsDto applyTemplateToReport(@PathVariable Long reportId, @PathVariable Long templateId) {
        return reportTemplateUsageService.applyTemplateToReport(reportId, templateId);
    }
}