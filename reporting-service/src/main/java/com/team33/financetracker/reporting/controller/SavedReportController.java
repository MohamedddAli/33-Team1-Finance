<<<<<<< HEAD
package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;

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
            @RequestParam ReportType reportType,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return savedReportService.getReportsByTypeAndDateRange(reportType, startDate, endDate);
    }

    @GetMapping("/status")
    public List<SavedReport> getReportsByStatus(@RequestParam ReportStatus status) {
        return savedReportService.getReportsByStatus(status);
    }

    @PostMapping("/generate")
    public ResponseEntity<SavedReport> generateReport(@RequestBody GenerateReportRequest request) {
        SavedReport generatedReport = savedReportService.generateReportForPeriod(request);
        return new ResponseEntity<>(generatedReport, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/details")
    public ResponseEntity<ReportDetailsDto> getReportDetails(@PathVariable Long id) {
        ReportDetailsDto reportDetails = savedReportService.getReportDetails(id);
        return ResponseEntity.ok(reportDetails);
    }

    @GetMapping("/users/{userId}/summary")
    public UserReportSummaryDTO getUserReportSummary(@PathVariable Long userId) {
        return savedReportService.getUserReportSummary(userId);
    }

    @GetMapping("/analytics")
    public ReportAnalyticsDTO getReportAnalytics() {
        return savedReportService.getReportAnalytics();
    }

    @PutMapping("/{id}/regenerate")
    public ResponseEntity<SavedReport> regenerateFailedReport(@PathVariable Long id) {
        SavedReport updatedReport = savedReportService.regenerateFailedReport(id);
        return ResponseEntity.ok(updatedReport);
    }
=======
package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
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
            @RequestParam ReportType reportType,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return savedReportService.getReportsByTypeAndDateRange(reportType, startDate, endDate);
    }

    @GetMapping("/status")
    public List<SavedReport> getReportsByStatus(@RequestParam ReportStatus status) {
        return savedReportService.getReportsByStatus(status);
    }

    @PostMapping("/generate")
    public ResponseEntity<SavedReport> generateReport(@RequestBody GenerateReportRequest request) {
        SavedReport generatedReport = savedReportService.generateReportForPeriod(request);
        return new ResponseEntity<>(generatedReport, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/details")
    public ResponseEntity<ReportDetailsDto> getReportDetails(@PathVariable Long id) {
        ReportDetailsDto reportDetails = savedReportService.getReportDetails(id);
        return ResponseEntity.ok(reportDetails);
    }

    @GetMapping("/users/{userId}/summary")
    public UserReportSummaryDTO getUserReportSummary(@PathVariable Long userId) {
        return savedReportService.getUserReportSummary(userId);
    }

    @GetMapping("/analytics")
    public ReportAnalyticsDTO getReportAnalytics() {
        return savedReportService.getReportAnalytics();
    }

    @PutMapping("/{id}/regenerate")
    public ResponseEntity<SavedReport> regenerateFailedReport(@PathVariable Long id) {
        SavedReport updatedReport = savedReportService.regenerateFailedReport(id);
        return ResponseEntity.ok(updatedReport);
    }

    @PutMapping("/{id}/regenerate-with-snapshot")
    public ResponseEntity<RegenerateReportResult> regenerateReportWithSnapshot(
            @PathVariable Long id,
            @RequestBody(required = false) RegenerateReportRequest request
    ) {
        RegenerateReportResult result = savedReportService.regenerateReportWithSnapshot(id, request);
        return ResponseEntity.ok(result);
    }
>>>>>>> 6db7e12 (feat(reporting): S5-F10 financial health score service (43-14182))
}