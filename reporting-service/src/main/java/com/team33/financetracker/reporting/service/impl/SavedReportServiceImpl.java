package com.team33.financetracker.reporting.service.impl;

import com.team33.financetracker.reporting.dto.AppliedTemplateDto;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.SavedReportStatus;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SavedReportServiceImpl implements SavedReportService {

    private final SavedReportRepository savedReportRepository;

    public SavedReportServiceImpl(SavedReportRepository savedReportRepository) {
        this.savedReportRepository = savedReportRepository;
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
                        usage.getReportTemplate().getTemplateType() != null ? com.team33.financetracker.reporting.model.TemplateType.valueOf(usage.getReportTemplate().getTemplateType().toUpperCase()) : null,
                        usage.getPagesGenerated() != null ? BigDecimal.valueOf(usage.getPagesGenerated()) : BigDecimal.ZERO,
                        usage.getAppliedAt()
                ))
                .collect(Collectors.toList());

        BigDecimal totalPages = appliedTemplates.stream()
                .map(AppliedTemplateDto::pagesGenerated)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Convert ReportStatus to SavedReportStatus for the DTO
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
}