package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.dto.ReportTemplateUsageRequest;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportTemplate;
import com.team33.financetracker.reporting.model.ReportTemplateUsage;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.TemplateType;
import com.team33.financetracker.reporting.repository.ReportTemplateRepository;
import com.team33.financetracker.reporting.repository.ReportTemplateUsageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class ReportTemplateUsageService {

    private final ReportTemplateUsageRepository reportTemplateUsageRepository;
    private final SavedReportService savedReportService;
    private final ReportTemplateService reportTemplateService;
    private final ReportTemplateRepository reportTemplateRepository;

    public ReportTemplateUsageService(ReportTemplateUsageRepository reportTemplateUsageRepository,
                                      SavedReportService savedReportService,
                                      ReportTemplateService reportTemplateService,
                                      ReportTemplateRepository reportTemplateRepository) {
        this.reportTemplateUsageRepository = reportTemplateUsageRepository;
        this.savedReportService = savedReportService;
        this.reportTemplateService = reportTemplateService;
        this.reportTemplateRepository = reportTemplateRepository;
    }

    public List<ReportTemplateUsage> getAllUsages() {
        return reportTemplateUsageRepository.findAll();
    }

    public Optional<ReportTemplateUsage> getUsageById(Long id) {
        return reportTemplateUsageRepository.findById(id);
    }

    public ReportTemplateUsage createUsage(ReportTemplateUsageRequest request) {
        SavedReport savedReport = savedReportService.findReportOrThrow(request.getSavedReportId());
        ReportTemplate reportTemplate = reportTemplateService.findTemplateOrThrow(request.getReportTemplateId());

        ReportTemplateUsage usage = new ReportTemplateUsage();
        usage.setSavedReport(savedReport);
        usage.setReportTemplate(reportTemplate);
        usage.setPagesGenerated(request.getPagesGenerated() != null ? request.getPagesGenerated().doubleValue() : 0.0);

        if (request.getAppliedAt() != null) {
            usage.setAppliedAt(request.getAppliedAt());
        } else {
            usage.setAppliedAt(LocalDateTime.now());
        }

        return reportTemplateUsageRepository.save(usage);
    }

    public ReportTemplateUsage updateUsage(Long id, ReportTemplateUsageRequest request) {
        Optional<ReportTemplateUsage> existingUsage = reportTemplateUsageRepository.findById(id);

        if (existingUsage.isEmpty()) {
            return null;
        }

        SavedReport savedReport = savedReportService.findReportOrThrow(request.getSavedReportId());
        ReportTemplate reportTemplate = reportTemplateService.findTemplateOrThrow(request.getReportTemplateId());

        ReportTemplateUsage usage = existingUsage.get();
        usage.setSavedReport(savedReport);
        usage.setReportTemplate(reportTemplate);
        usage.setPagesGenerated(request.getPagesGenerated() != null ? request.getPagesGenerated().doubleValue() : 0.0);

        if (request.getAppliedAt() != null) {
            usage.setAppliedAt(request.getAppliedAt());
        } else {
            usage.setAppliedAt(LocalDateTime.now());
        }

        return reportTemplateUsageRepository.save(usage);
    }

    public void deleteUsage(Long id) {
        reportTemplateUsageRepository.deleteById(id);
    }

    @Transactional
    public ReportDetailsDto applyTemplateToReport(Long reportId, Long templateId) {
        SavedReport report = savedReportService.findReportOrThrow(reportId);
        validateReportStatus(report.getStatus());

        ReportTemplate template = reportTemplateService.findTemplateOrThrow(templateId);
        validateTemplate(template);

        if (reportTemplateUsageRepository.existsBySavedReportIdAndReportTemplateId(reportId, templateId)) {
            throw new ResponseStatusException(BAD_REQUEST, "template already applied");
        }

        BigDecimal pagesGenerated = calculatePagesGenerated(report, template);

        ReportTemplateUsage usage = new ReportTemplateUsage();
        usage.setSavedReport(report);
        usage.setReportTemplate(template);
        usage.setPagesGenerated(pagesGenerated.doubleValue());
        usage.setAppliedAt(LocalDateTime.now());

        Integer currentUses = template.getCurrentUses();
        if (currentUses == null) {
            currentUses = 0;
        }

        template.setCurrentUses(currentUses + 1);

        reportTemplateRepository.save(template);
        reportTemplateUsageRepository.save(usage);

        return savedReportService.getReportDetails(reportId);
    }

    private void validateReportStatus(ReportStatus status) {
        if (status != ReportStatus.PENDING) {
            throw new ResponseStatusException(BAD_REQUEST, "cannot apply template to a non-pending report");
        }
    }

    private void validateTemplate(ReportTemplate template) {
        if (template.getActive() == null || !template.getActive()) {
            throw new ResponseStatusException(BAD_REQUEST, "template is not active");
        }

        if (template.getExpiryDate() == null || !template.getExpiryDate().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(BAD_REQUEST, "template is expired");
        }

        if (template.getCurrentUses() != null
                && template.getMaxUses() != null
                && template.getCurrentUses() >= template.getMaxUses()) {
            throw new ResponseStatusException(BAD_REQUEST, "template usage limit reached");
        }
    }

    private BigDecimal calculatePagesGenerated(SavedReport report, ReportTemplate template) {
        long days = ChronoUnit.DAYS.between(report.getPeriodStart(), report.getPeriodEnd());

        BigDecimal duration = BigDecimal.valueOf(days);

        TemplateType templateType = null;
        if (template.getTemplateType() != null) {
            templateType = TemplateType.valueOf(template.getTemplateType().toUpperCase());
        }

        BigDecimal divisor = templateType == TemplateType.SUMMARY ? BigDecimal.valueOf(7.0) : BigDecimal.ONE;
        BigDecimal calculated = duration.divide(divisor, 1, RoundingMode.HALF_UP);

        BigDecimal maxPages = BigDecimal.valueOf(
                template.getMaxPages() != null ? template.getMaxPages() : 0.0
        ).setScale(1, RoundingMode.HALF_UP);

        return calculated.min(maxPages);
    }
}