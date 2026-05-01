<<<<<<< HEAD
package com.team33.financetracker.reporting.service.impl;

import com.team33.financetracker.reporting.dto.AppliedTemplateDto;
import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.SavedReportStatus;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
import java.time.temporal.ChronoUnit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SavedReportServiceImpl implements SavedReportService {

    private final SavedReportRepository savedReportRepository;

    public SavedReportServiceImpl(SavedReportRepository savedReportRepository) {
        this.savedReportRepository = savedReportRepository;
    }

    @Override
    public List<SavedReport> getAllReports() {
        return savedReportRepository.findAll();
    }

    @Override
    public Optional<SavedReport> getReportById(Long id) {
        return savedReportRepository.findById(id);
    }

    @Override
    public SavedReport createReport(SavedReport savedReport) {
        return savedReportRepository.save(savedReport);
    }

    @Override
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

    @Override
    public void deleteReport(Long id) {
        savedReportRepository.deleteById(id);
    }

    @Override
    public List<SavedReport> getReportsByType(ReportType reportType) {
        return savedReportRepository.findByReportType(reportType);
    }

    @Override
    public List<SavedReport> getReportsByStatus(ReportStatus status) {
        return savedReportRepository.findByStatus(status);
    }

    @Override
    public List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (reportType == null || startDate == null || endDate == null) {
            return List.of();
        }

        return savedReportRepository
                .findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
                        reportType,
                        startDate,
                        endDate
                );
    }

    @Override
    @Transactional
    public SavedReport generateReportForPeriod(GenerateReportRequest request) {
        SavedReport savedReport = new SavedReport();

        savedReport.setUserId(request.getUserId());
        savedReport.setName(request.getName());
        savedReport.setReportType(request.getReportType());
        savedReport.setPeriodStart(request.getPeriodStart());
        savedReport.setPeriodEnd(request.getPeriodEnd());
        savedReport.setReportConfig(request.getReportConfig());
        savedReport.setStatus(ReportStatus.GENERATED);
        savedReport.setCreatedAt(LocalDateTime.now());

        return savedReportRepository.save(savedReport);
    }

    @Override
    public SavedReport findReportOrThrow(Long id) {
        return savedReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found with id: " + id));
    }

    @Override
    public ReportDetailsDto getReportDetails(Long id) {
        SavedReport report = findReportOrThrow(id);

        List<AppliedTemplateDto> appliedTemplates = report.getReportTemplateUsages().stream()
                .map(usage -> new AppliedTemplateDto(
                        usage.getReportTemplate().getCode(),
                        usage.getReportTemplate().getTemplateType() != null
                                ? com.team33.financetracker.reporting.model.TemplateType.valueOf(
                                usage.getReportTemplate().getTemplateType().toUpperCase()
                        )
                                : null,
                        usage.getPagesGenerated() != null
                                ? BigDecimal.valueOf(usage.getPagesGenerated())
                                : BigDecimal.ZERO,
                        usage.getAppliedAt()
                ))
                .collect(Collectors.toList());

        BigDecimal totalPages = appliedTemplates.stream()
                .map(AppliedTemplateDto::pagesGenerated)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        SavedReportStatus savedReportStatus = SavedReportStatus.valueOf(report.getStatus().name());

        return new ReportDetailsDto(
                report.getId(),
                report.getUserId(),
                report.getName(),
                report.getReportType(),
                savedReportStatus,
                report.getReportConfig(),
                appliedTemplates,
                totalPages,
                appliedTemplates.size()
        );
    }

    @Override
    public UserReportSummaryDTO getUserReportSummary(Long userId) {
        List<SavedReport> reports = savedReportRepository.findAll();

        Long totalReports = 0L;
        Long generatedCount = 0L;
        Map<String, Integer> typeBreakdown = new HashMap<>();

        for (SavedReport report : reports) {
            if (report.getUserId() != null && report.getUserId().equals(userId)) {
                totalReports++;

                if (report.getStatus() == ReportStatus.GENERATED) {
                    generatedCount++;
                }

                if (report.getReportType() != null) {
                    String type = report.getReportType().name();
                    typeBreakdown.put(type, typeBreakdown.getOrDefault(type, 0) + 1);
                }
            }
        }

        return new UserReportSummaryDTO(
                userId,
                totalReports,
                generatedCount,
                typeBreakdown
        );
    }

    @Override
    public ReportAnalyticsDTO getReportAnalytics() {
        List<SavedReport> reports = savedReportRepository.findAll();

        Long totalReports = (long) reports.size();
        Long totalGenerated = 0L;
        Long archivedCount = 0L;
        Long failedCount = 0L;

        long totalPeriodDays = 0L;
        long reportsWithPeriod = 0L;

        for (SavedReport report : reports) {
            if (report.getStatus() == ReportStatus.GENERATED) {
                totalGenerated++;
            }

            if (report.getStatus() == ReportStatus.ARCHIVED) {
                archivedCount++;
            }

            if (report.getStatus() == ReportStatus.FAILED) {
                failedCount++;
            }

            if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
                long days = ChronoUnit.DAYS.between(report.getPeriodStart(), report.getPeriodEnd());
                totalPeriodDays += days;
                reportsWithPeriod++;
            }
        }

        Double averagePeriodDays = 0.0;

        if (reportsWithPeriod > 0) {
            averagePeriodDays = (double) totalPeriodDays / reportsWithPeriod;
        }

        return new ReportAnalyticsDTO(
                totalGenerated,
                totalReports,
                averagePeriodDays,
                archivedCount,
                failedCount
        );
    }

    @Override
    @Transactional
    public SavedReport regenerateFailedReport(Long id) {
        SavedReport report = savedReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found with id: " + id));

        if (report.getStatus() != ReportStatus.FAILED) {
            throw new BadRequestException("Only FAILED reports can be regenerated");
        }

        report.setStatus(ReportStatus.GENERATED);

        Map<String, Object> config = report.getReportConfig();
        if (config == null) {
            config = new HashMap<>();
        }

        Object retryValue = config.get("retryAttempt");
        int retryAttempt = 0;

        if (retryValue instanceof Number) {
            retryAttempt = ((Number) retryValue).intValue();
        } else if (retryValue instanceof String) {
            try {
                retryAttempt = Integer.parseInt((String) retryValue);
            } catch (NumberFormatException ignored) {
                retryAttempt = 0;
            }
        }

        config.put("retryAttempt", retryAttempt + 1);
        config.put("generationStatus", "success");

        report.setReportConfig(config);

        return savedReportRepository.save(report);
    }
=======
package com.team33.financetracker.reporting.service.impl;

import com.team33.financetracker.reporting.dto.AppliedTemplateDto;
import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.SavedReportStatus;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
import java.time.temporal.ChronoUnit;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;
import com.team33.financetracker.reporting.strategy.RegenerationStrategy;
import com.team33.financetracker.reporting.strategy.RegenerationStrategySelector;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SavedReportServiceImpl implements SavedReportService {

    private final SavedReportRepository savedReportRepository;
    private final RegenerationStrategySelector regenerationStrategySelector;

    public SavedReportServiceImpl(SavedReportRepository savedReportRepository,
                                  RegenerationStrategySelector regenerationStrategySelector) {
        this.savedReportRepository = savedReportRepository;
        this.regenerationStrategySelector = regenerationStrategySelector;
    }

    @Override
    public List<SavedReport> getAllReports() {
        return savedReportRepository.findAll();
    }

    @Override
    public Optional<SavedReport> getReportById(Long id) {
        return savedReportRepository.findById(id);
    }

    @Override
    public SavedReport createReport(SavedReport savedReport) {
        return savedReportRepository.save(savedReport);
    }

    @Override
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

    @Override
    public void deleteReport(Long id) {
        savedReportRepository.deleteById(id);
    }

    @Override
    public List<SavedReport> getReportsByType(ReportType reportType) {
        return savedReportRepository.findByReportType(reportType);
    }

    @Override
    public List<SavedReport> getReportsByStatus(ReportStatus status) {
        return savedReportRepository.findByStatus(status);
    }

    @Override
    public List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (reportType == null || startDate == null || endDate == null) {
            return List.of();
        }

        return savedReportRepository
                .findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
                        reportType,
                        startDate,
                        endDate
                );
    }

    @Override
    @Transactional
    public SavedReport generateReportForPeriod(GenerateReportRequest request) {
        SavedReport savedReport = new SavedReport();

        savedReport.setUserId(request.getUserId());
        savedReport.setName(request.getName());
        savedReport.setReportType(request.getReportType());
        savedReport.setPeriodStart(request.getPeriodStart());
        savedReport.setPeriodEnd(request.getPeriodEnd());
        savedReport.setReportConfig(request.getReportConfig());
        savedReport.setStatus(ReportStatus.GENERATED);
        savedReport.setCreatedAt(LocalDateTime.now());

        return savedReportRepository.save(savedReport);
    }

    @Override
    public SavedReport findReportOrThrow(Long id) {
        return savedReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found with id: " + id));
    }

    @Override
    public ReportDetailsDto getReportDetails(Long id) {
        SavedReport report = findReportOrThrow(id);

        List<AppliedTemplateDto> appliedTemplates = report.getReportTemplateUsages().stream()
                .map(usage -> new AppliedTemplateDto(
                        usage.getReportTemplate().getCode(),
                        usage.getReportTemplate().getTemplateType() != null
                                ? com.team33.financetracker.reporting.model.TemplateType.valueOf(
                                usage.getReportTemplate().getTemplateType().toUpperCase()
                        )
                                : null,
                        usage.getPagesGenerated() != null
                                ? BigDecimal.valueOf(usage.getPagesGenerated())
                                : BigDecimal.ZERO,
                        usage.getAppliedAt()
                ))
                .collect(Collectors.toList());

        BigDecimal totalPages = appliedTemplates.stream()
                .map(AppliedTemplateDto::pagesGenerated)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        SavedReportStatus savedReportStatus = SavedReportStatus.valueOf(report.getStatus().name());

        return new ReportDetailsDto(
                report.getId(),
                report.getUserId(),
                report.getName(),
                report.getReportType(),
                savedReportStatus,
                report.getReportConfig(),
                appliedTemplates,
                totalPages,
                appliedTemplates.size()
        );
    }

    @Override
    public UserReportSummaryDTO getUserReportSummary(Long userId) {
        List<SavedReport> reports = savedReportRepository.findAll();

        Long totalReports = 0L;
        Long generatedCount = 0L;
        Map<String, Integer> typeBreakdown = new HashMap<>();

        for (SavedReport report : reports) {
            if (report.getUserId() != null && report.getUserId().equals(userId)) {
                totalReports++;

                if (report.getStatus() == ReportStatus.GENERATED) {
                    generatedCount++;
                }

                if (report.getReportType() != null) {
                    String type = report.getReportType().name();
                    typeBreakdown.put(type, typeBreakdown.getOrDefault(type, 0) + 1);
                }
            }
        }

        return new UserReportSummaryDTO(
                userId,
                totalReports,
                generatedCount,
                typeBreakdown
        );
    }

    @Override
    public ReportAnalyticsDTO getReportAnalytics() {
        List<SavedReport> reports = savedReportRepository.findAll();

        Long totalReports = (long) reports.size();
        Long totalGenerated = 0L;
        Long archivedCount = 0L;
        Long failedCount = 0L;

        long totalPeriodDays = 0L;
        long reportsWithPeriod = 0L;

        for (SavedReport report : reports) {
            if (report.getStatus() == ReportStatus.GENERATED) {
                totalGenerated++;
            }

            if (report.getStatus() == ReportStatus.ARCHIVED) {
                archivedCount++;
            }

            if (report.getStatus() == ReportStatus.FAILED) {
                failedCount++;
            }

            if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
                long days = ChronoUnit.DAYS.between(report.getPeriodStart(), report.getPeriodEnd());
                totalPeriodDays += days;
                reportsWithPeriod++;
            }
        }

        Double averagePeriodDays = 0.0;

        if (reportsWithPeriod > 0) {
            averagePeriodDays = (double) totalPeriodDays / reportsWithPeriod;
        }

        return new ReportAnalyticsDTO(
                totalGenerated,
                totalReports,
                averagePeriodDays,
                archivedCount,
                failedCount
        );
    }

    @Override
    @Transactional
    public SavedReport regenerateFailedReport(Long id) {
        SavedReport report = savedReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found with id: " + id));

        if (report.getStatus() != ReportStatus.FAILED) {
            throw new BadRequestException("Only FAILED reports can be regenerated");
        }

        report.setStatus(ReportStatus.GENERATED);

        Map<String, Object> config = report.getReportConfig();
        if (config == null) {
            config = new HashMap<>();
        }

        Object retryValue = config.get("retryAttempt");
        int retryAttempt = 0;

        if (retryValue instanceof Number) {
            retryAttempt = ((Number) retryValue).intValue();
        } else if (retryValue instanceof String) {
            try {
                retryAttempt = Integer.parseInt((String) retryValue);
            } catch (NumberFormatException ignored) {
                retryAttempt = 0;
            }
        }

        config.put("retryAttempt", retryAttempt + 1);
        config.put("generationStatus", "success");

        report.setReportConfig(config);

        return savedReportRepository.save(report);
    }

    @Override
    @Transactional
    public RegenerateReportResult regenerateReportWithSnapshot(Long id, RegenerateReportRequest request) {
        SavedReport report = findReportOrThrow(id);

        if (request == null) {
            request = new RegenerateReportRequest();
        }

        RegenerationStrategy strategy = regenerationStrategySelector.select(report, request);

        return strategy.regenerate(report, request);
    }
>>>>>>> 6db7e12 (feat(reporting): S5-F10 financial health score service (43-14182))
}