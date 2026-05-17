package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.ReportAuditSummaryDTO;
import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;
import com.team33.financetracker.reporting.service.ReportingAnalyticsService;
import com.team33.financetracker.reporting.service.ReportAuditSummaryService;
import com.team33.financetracker.reporting.exception.BadRequestException;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports/analytics")
public class AnalyticsController {

    private final ReportAuditSummaryService auditSummaryService;
    private final ReportingAnalyticsService analyticsService;

    public AnalyticsController(ReportAuditSummaryService auditSummaryService,
                               ReportingAnalyticsService analyticsService) {
        this.auditSummaryService = auditSummaryService;
        this.analyticsService = analyticsService;
    }

    @GetMapping("/audit")
    public ResponseEntity<List<ReportAuditSummaryDTO>> getReportGenerationAudit(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        List<ReportAuditSummaryDTO> audit = auditSummaryService.getReportGenerationAudit(startDate, endDate, authHeader);
        return ResponseEntity.ok(audit);
    }

    @GetMapping("/health")
    public ResponseEntity<FinancialHealthScoreDTO> getFinancialHealthScore(
            @RequestParam Long userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("Start date cannot be after end date");
        }

        FinancialHealthScoreDTO score = analyticsService.getFinancialHealthScore(userId, startDate, endDate, authHeader);
        return ResponseEntity.ok(score);
    }
}
