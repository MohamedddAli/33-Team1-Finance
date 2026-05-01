package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.TemplateUsageDto;
import com.team33.financetracker.reporting.model.TemplateType;
import com.team33.financetracker.reporting.repository.ReportTemplateRepository;
import com.team33.financetracker.reporting.repository.TemplateUsageProjection;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class TemplateUsageReportService {

    private final ReportTemplateRepository reportTemplateRepository;

    public TemplateUsageReportService(ReportTemplateRepository reportTemplateRepository) {
        this.reportTemplateRepository = reportTemplateRepository;
    }

    public List<TemplateUsageDto> getTopUsedTemplates(int limit) {
        if (limit <= 0) {
            throw new ResponseStatusException(BAD_REQUEST, "limit must be greater than zero");
        }

        return reportTemplateRepository.findTopUsedTemplates(limit)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private TemplateUsageDto toDto(TemplateUsageProjection projection) {
        LocalDateTime expiryDate = projection.getExpiryDate();
        boolean expired = expiryDate != null && expiryDate.isBefore(LocalDateTime.now());

        TemplateType templateType = null;
        if (projection.getTemplateType() != null) {
            templateType = TemplateType.valueOf(projection.getTemplateType().toUpperCase());
        }

        return new TemplateUsageDto(
                projection.getTemplateId(),
                projection.getCode(),
                templateType,
                projection.getMaxPages(),
                projection.getTimesUsed(),
                projection.getTotalPagesGenerated() == null ? BigDecimal.ZERO : projection.getTotalPagesGenerated(),
                Boolean.TRUE.equals(projection.getActive()),
                expired
        );
    }
}