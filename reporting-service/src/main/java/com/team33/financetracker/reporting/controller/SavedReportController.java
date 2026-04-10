package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class SavedReportController {

    private final SavedReportService savedReportService;

    public SavedReportController(SavedReportService savedReportService) {
        this.savedReportService = savedReportService;
    }

    @GetMapping("/analytics")
    public ResponseEntity<ReportAnalyticsDTO> getReportAnalytics(
            @RequestParam java.time.LocalDate startDate,
            @RequestParam java.time.LocalDate endDate
    ) {
        ReportAnalyticsDTO dto = savedReportService.getReportAnalytics(startDate, endDate);
        return ResponseEntity.ok(dto);
    }
}