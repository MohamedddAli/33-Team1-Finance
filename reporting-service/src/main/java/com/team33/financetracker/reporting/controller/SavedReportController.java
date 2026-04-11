package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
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

    @GetMapping("/user/{userId}/summary")
    public ResponseEntity<UserReportSummaryDTO> getUserReportSummary(@PathVariable Long userId) {
        UserReportSummaryDTO summary = savedReportService.getUserReportSummary(userId);
        return ResponseEntity.ok(summary);
    }
}