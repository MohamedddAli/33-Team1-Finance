package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class SavedReportController {

    private final SavedReportService savedReportService;

    public SavedReportController(SavedReportService savedReportService) {
        this.savedReportService = savedReportService;
    }

    @PutMapping("/{id}/archive")
    public ResponseEntity<SavedReport> archiveReport(
            @PathVariable Long id,
            @RequestBody ArchiveReportRequest request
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