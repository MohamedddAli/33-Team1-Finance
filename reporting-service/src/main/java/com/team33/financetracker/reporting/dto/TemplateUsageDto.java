package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.TemplateType;

import java.math.BigDecimal;

public record TemplateUsageDto(
        Long templateId,
        String code,
        TemplateType templateType,
        Double maxPages,
        Integer timesUsed,
        BigDecimal totalPagesGenerated,
        boolean active,
        boolean expired
) {
}