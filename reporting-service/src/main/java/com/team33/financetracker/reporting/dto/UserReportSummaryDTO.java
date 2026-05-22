package com.team33.financetracker.reporting.dto;

import java.util.HashMap;
import java.util.Map;

public class UserReportSummaryDTO {

    private Long userId;
    private Long totalReports;
    private Long generatedCount;
    private Map<String, Integer> typeBreakdown = new HashMap<>();

    public UserReportSummaryDTO() {
    }

    public UserReportSummaryDTO(Long userId, Long totalReports, Long generatedCount, Map<String, Integer> typeBreakdown) {
        this.userId = userId;
        this.totalReports = totalReports;
        this.generatedCount = generatedCount;
        this.typeBreakdown = typeBreakdown;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getTotalReports() {
        return totalReports;
    }

    public Long getGeneratedCount() {
        return generatedCount;
    }

    public Map<String, Integer> getTypeBreakdown() {
        return typeBreakdown;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setTotalReports(Long totalReports) {
        this.totalReports = totalReports;
    }

    public void setGeneratedCount(Long generatedCount) {
        this.generatedCount = generatedCount;
    }

    public void setTypeBreakdown(Map<String, Integer> typeBreakdown) {
        this.typeBreakdown = typeBreakdown;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long userId;
        private Long totalReports;
        private Long generatedCount;
        private Map<String, Integer> typeBreakdown = new HashMap<>();

        public Builder userId(Long userId) { this.userId = userId; return this; }
        public Builder totalReports(Long totalReports) { this.totalReports = totalReports; return this; }
        public Builder generatedCount(Long generatedCount) { this.generatedCount = generatedCount; return this; }
        public Builder typeBreakdown(Map<String, Integer> typeBreakdown) { this.typeBreakdown = typeBreakdown; return this; }

        public UserReportSummaryDTO build() {
            return new UserReportSummaryDTO(userId, totalReports, generatedCount, typeBreakdown);
        }
    }
}
