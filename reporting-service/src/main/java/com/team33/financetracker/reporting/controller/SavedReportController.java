package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ArchiveReportRequest;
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
        SavedReport archivedReport = savedReportService.archiveReport(id, request);
        return ResponseEntity.ok(archivedReport);
    }
}