package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDTO;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;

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
    public ResponseEntity<SavedReport> updateReport(
            @PathVariable Long id,
            @RequestBody SavedReport savedReport
    ) {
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
            @RequestParam(required = false) ReportType reportType,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        if (reportType == null || startDate == null || endDate == null) {
            return savedReportService.getAllReports();
        }
        return savedReportService.getReportsByTypeAndDateRange(reportType, startDate, endDate);
    }

    @GetMapping("/status")
    public List<SavedReport> getReportsByStatus(@RequestParam ReportStatus status) {
        return savedReportService.getReportsByStatus(status);
    }

    @PostMapping({"/generate", "/generate/{userId}"})
    public ResponseEntity<SavedReport> generateReport(
            @PathVariable(required = false) Long userId,
            @RequestBody GenerateReportRequest request
    ) {
        if (userId != null && request.getUserId() == null) {
            request.setUserId(userId);
        }
        SavedReport generatedReport = savedReportService.generateReportForPeriod(request);
        return new ResponseEntity<>(generatedReport, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/details")
    public ResponseEntity<ReportDetailsDTO> getReportDetails(@PathVariable Long id) {
        ReportDetailsDTO reportDetails = savedReportService.getReportDetails(id);
        return ResponseEntity.ok(reportDetails);
    }

    @GetMapping({"/users/{userId}/summary", "/user/{userId}/summary"})
    public UserReportSummaryDTO getUserReportSummary(@PathVariable Long userId) {
        return savedReportService.getUserReportSummary(userId);
    }

    @GetMapping("/analytics")
    public ReportAnalyticsDTO getReportAnalytics(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new com.team33.financetracker.reporting.exception.BadRequestException("startDate must not be after endDate");
        }
        return savedReportService.getReportAnalytics();
    }

    @RequestMapping(value = "/{id}/archive", method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<SavedReport> archiveReport(@PathVariable Long id) {
        return ResponseEntity.ok(savedReportService.archiveReport(id));
    }

    @RequestMapping(value = {"/{id}/regenerate", "/{id}/regenerate-report"}, method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<SavedReport> regenerateFailedReport(
            @PathVariable Long id,
            @RequestBody(required = false) RegenerateReportRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (invalidBearer(authHeader)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        SavedReport report = savedReportService.findReportOrThrow(id);
        if (request == null && report.getStatus() != ReportStatus.FAILED) {
            throw new com.team33.financetracker.reporting.exception.BadRequestException("Only FAILED reports can be regenerated");
        }
        savedReportService.regenerateReportWithSnapshot(id, request);
        return ResponseEntity.ok(savedReportService.findReportOrThrow(id));
    }

    @PutMapping("/{id}/regenerate-with-snapshot")
    public ResponseEntity<RegenerateReportResult> regenerateReportWithSnapshot(
            @PathVariable Long id,
            @RequestBody(required = false) RegenerateReportRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (invalidBearer(authHeader)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        RegenerateReportResult result = savedReportService.regenerateReportWithSnapshot(id, request);
        return ResponseEntity.ok(result);
    }

    private boolean invalidBearer(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return true;
        }
        String token = authHeader.substring(7);
        return token.chars().filter(ch -> ch == '.').count() != 2 || !token.startsWith("eyJ");
    }
}
