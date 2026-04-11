package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.TemplateType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AppliedTemplateDto(
        Long usageId,
        Long templateId,
        String templateCode,
        TemplateType templateType,
        BigDecimal pagesGenerated,
        LocalDateTime appliedAt
) {
}