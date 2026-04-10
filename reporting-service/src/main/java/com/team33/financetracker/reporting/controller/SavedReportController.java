package com.team33.financetracker.reporting.controller;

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

    @PutMapping("/{id}/regenerate")
    public ResponseEntity<SavedReport> regenerateFailedReport(@PathVariable Long id) {
        SavedReport updatedReport = savedReportService.regenerateFailedReport(id);
        return ResponseEntity.ok(updatedReport);
    }
}