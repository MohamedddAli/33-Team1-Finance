package com.team33.financetracker.reporting.dto;

import com.team33.financetracker.reporting.model.TemplateType;

import java.math.BigDecimal;

public record TemplateUsageDTO(
        Long templateId,
        String code,
        TemplateType templateType,
        Double maxPages,
        Integer timesUsed,
        BigDecimal totalPagesGenerated,
        Boolean active,
        Boolean expired
) {
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long templateId;
        private String code;
        private TemplateType templateType;
        private Double maxPages;
        private Integer timesUsed;
        private BigDecimal totalPagesGenerated;
        private Boolean active;
        private Boolean expired;

        public Builder templateId(Long templateId) { this.templateId = templateId; return this; }
        public Builder code(String code) { this.code = code; return this; }
        public Builder templateType(TemplateType templateType) { this.templateType = templateType; return this; }
        public Builder maxPages(Double maxPages) { this.maxPages = maxPages; return this; }
        public Builder timesUsed(Integer timesUsed) { this.timesUsed = timesUsed; return this; }
        public Builder totalPagesGenerated(BigDecimal totalPagesGenerated) { this.totalPagesGenerated = totalPagesGenerated; return this; }
        public Builder active(Boolean active) { this.active = active; return this; }
        public Builder expired(Boolean expired) { this.expired = expired; return this; }

        public TemplateUsageDTO build() {
            return new TemplateUsageDTO(templateId, code, templateType, maxPages, timesUsed, totalPagesGenerated, active, expired);
        }
    }
}
