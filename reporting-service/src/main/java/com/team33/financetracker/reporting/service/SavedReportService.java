package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class SavedReportService {

    private final SavedReportRepository savedReportRepository;
    private final ReportTemplateUsageRepository reportTemplateUsageRepository;

    public SavedReportService(
            SavedReportRepository savedReportRepository,
            ReportTemplateUsageRepository reportTemplateUsageRepository
    ) {
        this.savedReportRepository = savedReportRepository;
        this.reportTemplateUsageRepository = reportTemplateUsageRepository;
    }

    public List<SavedReport> getAllReports() {
        return savedReportRepository.findAll();
    }

    public Optional<SavedReport> getReportById(Long id) {
        return savedReportRepository.findById(id);
    }

    public SavedReport findReportOrThrow(Long id) {
        return savedReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "report not found"));
    }

    public SavedReport createReport(SavedReport savedReport) {
        return savedReportRepository.save(savedReport);
    }

    public SavedReport updateReport(Long id, SavedReport savedReport) {
        Optional<SavedReport> existingReport = savedReportRepository.findById(id);
        if (existingReport.isPresent()) {
            SavedReport report = existingReport.get();

            report.setReportType(savedReport.getReportType());
            report.setPeriodStart(savedReport.getPeriodStart());
            report.setPeriodEnd(savedReport.getPeriodEnd());
            report.setGeneratedAt(savedReport.getGeneratedAt());
            report.setGeneratedBy(savedReport.getGeneratedBy());
            report.setFilePath(savedReport.getFilePath());
            report.setStatus(savedReport.getStatus());

            return savedReportRepository.save(report);
        }
        return null;
    }

    public void deleteReport(Long id) {
        savedReportRepository.deleteById(id);
    }

    public List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return savedReportRepository.findByReportTypeAndPeriodStartBetween(reportType, startDate, endDate);
    }

    public ReportAnalyticsDTO getReportAnalytics(LocalDate startDate, LocalDate endDate) {
        List<Object[]> result = savedReportRepository.getReportAnalyticsByDateRange(startDate, endDate);

        if (result == null || result.isEmpty()) {
            return new ReportAnalyticsDTO(0, 0, 0.0, 0, 0);
        }
        return savedReportRepository.findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
                reportType,
                startDate,
                endDate
        );
    }

    public ReportDetailsDto getReportDetails(Long reportId) {
        return toDetailsDto(findReportOrThrow(reportId));
    }

    public ReportDetailsDto toDetailsDto(SavedReport savedReport) {
        List<AppliedTemplateDto> appliedTemplates = reportTemplateUsageRepository
                .findBySavedReportIdOrderByAppliedAtAsc(savedReport.getId())
                .stream()
                .map(this::toAppliedTemplateDto)
                .toList();

        BigDecimal totalPages = appliedTemplates.stream()
                .map(AppliedTemplateDto::pagesGenerated)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ReportDetailsDto(
                savedReport.getId(),
                savedReport.getUserId(),
                savedReport.getName(),
                savedReport.getReportType(),
                savedReport.getStatus(),
                savedReport.getReportConfig(),
                appliedTemplates,
                totalPages,
                appliedTemplates.size()
        );
    }

    @Transactional
    public SavedReport generateReportForPeriod(GenerateReportRequest request) {
        SavedReport savedReport = new SavedReport();
        savedReport.setUserId(request.getUserId());
        savedReport.setName(request.getName());
        savedReport.setReportType(request.getReportType());
        savedReport.setPeriodStart(request.getPeriodStart());
        savedReport.setPeriodEnd(request.getPeriodEnd());
        savedReport.setReportConfig(request.getReportConfig());
        savedReport.setStatus(SavedReportStatus.GENERATED);
        savedReport.setCreatedAt(LocalDateTime.now());
        return savedReportRepository.save(savedReport);
    }

        Object[] row = result.get(0);

        long totalReports = row[0] != null ? ((Number) row[0]).longValue() : 0;
        double averagePeriodDays = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
        long archivedCount = row[2] != null ? ((Number) row[2]).longValue() : 0;
        long failedCount = row[3] != null ? ((Number) row[3]).longValue() : 0;

        long totalGenerated = totalReports - failedCount;

        return new ReportAnalyticsDTO(
                totalGenerated,
                totalReports,
                averagePeriodDays,
                archivedCount,
                failedCount
        );
    }
}