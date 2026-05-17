package com.team33.financetracker.reporting.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;

@JsonDeserialize(builder = ReportAuditSummaryDTO.Builder.class)
public class ReportAuditSummaryDTO {
    private final String reportType;
    private final Long successCount;
    private final Long failureCount;
    private final Double successRate;
    private final Double totalPagesProduced;
    private final Long regenerationCount;

    private ReportAuditSummaryDTO(Builder builder) {
        this.reportType = builder.reportType;
        this.successCount = builder.successCount;
        this.failureCount = builder.failureCount;
        this.successRate = builder.successRate;
        this.totalPagesProduced = builder.totalPagesProduced;
        this.regenerationCount = builder.regenerationCount;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getReportType() {
        return reportType;
    }

    public Long getSuccessCount() {
        return successCount;
    }

    public Long getFailureCount() {
        return failureCount;
    }

    public Double getSuccessRate() {
        return successRate;
    }

    public Double getTotalPagesProduced() {
        return totalPagesProduced;
    }

    public Long getRegenerationCount() {
        return regenerationCount;
    }

    @JsonPOJOBuilder(withPrefix = "")
    public static class Builder {
        private String reportType;
        private Long successCount;
        private Long failureCount;
        private Double successRate;
        private Double totalPagesProduced;
        private Long regenerationCount;

        public Builder reportType(String reportType) {
            this.reportType = reportType;
            return this;
        }

        public Builder successCount(Long successCount) {
            this.successCount = successCount;
            return this;
        }

        public Builder failureCount(Long failureCount) {
            this.failureCount = failureCount;
            return this;
        }

        public Builder successRate(Double successRate) {
            this.successRate = successRate;
            return this;
        }

        public Builder totalPagesProduced(Double totalPagesProduced) {
            this.totalPagesProduced = totalPagesProduced;
            return this;
        }

        public Builder regenerationCount(Long regenerationCount) {
            this.regenerationCount = regenerationCount;
            return this;
        }

        public ReportAuditSummaryDTO build() {
            return new ReportAuditSummaryDTO(this);
        }
    }
}
