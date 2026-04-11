package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.service.SavedReportService;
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

    public SavedReportController(SavedReportService savedReportService) {
        this.savedReportService = savedReportService;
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

    @PostMapping
    public ResponseEntity<SavedReport> createReport(@RequestBody SavedReport savedReport) {
        SavedReport createdReport = savedReportService.createReport(savedReport);
        return new ResponseEntity<>(createdReport, HttpStatus.CREATED);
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

    @GetMapping("/analytics")
    public ResponseEntity<ReportAnalyticsDTO> getReportAnalytics(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        ReportAnalyticsDTO dto = savedReportService.getReportAnalytics(startDate, endDate);
        return ResponseEntity.ok(dto);
    }
}