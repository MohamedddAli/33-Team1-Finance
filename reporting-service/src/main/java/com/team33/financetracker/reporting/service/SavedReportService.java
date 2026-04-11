package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.AppliedTemplateDto;
import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.model.ReportTemplateUsage;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.SavedReportStatus;
import com.team33.financetracker.reporting.repository.ReportTemplateUsageRepository;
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

    public SavedReport updateReport(Long id, SavedReport updatedReport) {
        Optional<SavedReport> existingReport = savedReportRepository.findById(id);
        if (existingReport.isPresent()) {
            SavedReport report = existingReport.get();
            report.setUserId(updatedReport.getUserId());
            report.setName(updatedReport.getName());
            report.setReportType(updatedReport.getReportType());
            report.setPeriodStart(updatedReport.getPeriodStart());
            report.setPeriodEnd(updatedReport.getPeriodEnd());
            report.setStatus(updatedReport.getStatus());
            report.setReportConfig(updatedReport.getReportConfig());
            return savedReportRepository.save(report);
        }
        return null;
    }

    public void deleteReport(Long id) {
        savedReportRepository.deleteById(id);
    }

    public List<SavedReport> getReportsByType(ReportType reportType) {
        return savedReportRepository.findByReportType(reportType);
    }

    public List<SavedReport> getReportsByStatus(SavedReportStatus status) {
        return savedReportRepository.findByStatus(status);
    }

    public List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (reportType == null || startDate == null || endDate == null) {
            return List.of();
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

    private AppliedTemplateDto toAppliedTemplateDto(ReportTemplateUsage usage) {
        return new AppliedTemplateDto(
                usage.getReportTemplate().getCode(),
                usage.getReportTemplate().getTemplateType(),
                usage.getPagesGenerated(),
                usage.getAppliedAt()
        );
    }
}