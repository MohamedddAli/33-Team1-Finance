package com.team33.financetracker.reporting.dto;

public class ReportAnalyticsDTO {

    private Long totalGenerated;
    private Long totalReports;
    private Double averagePeriodDays;
    private Long archivedCount;
    private Long failedCount;

    public ReportAnalyticsDTO() {
    }

    public ReportAnalyticsDTO(Long totalGenerated, Long totalReports, Double averagePeriodDays,
                              Long archivedCount, Long failedCount) {
        this.totalGenerated = totalGenerated;
        this.totalReports = totalReports;
        this.averagePeriodDays = averagePeriodDays;
        this.archivedCount = archivedCount;
        this.failedCount = failedCount;
    }

    public Long getTotalGenerated() {
        return totalGenerated;
    }

    public void setTotalGenerated(Long totalGenerated) {
        this.totalGenerated = totalGenerated;
    }

    public Long getTotalReports() {
        return totalReports;
    }

    public void setTotalReports(Long totalReports) {
        this.totalReports = totalReports;
    }

    public Double getAveragePeriodDays() {
        return averagePeriodDays;
    }

    public void setAveragePeriodDays(Double averagePeriodDays) {
        this.averagePeriodDays = averagePeriodDays;
    }

    public Long getArchivedCount() {
        return archivedCount;
    }

    public void setArchivedCount(Long archivedCount) {
        this.archivedCount = archivedCount;
    }

    public Long getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(Long failedCount) {
        this.failedCount = failedCount;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long totalGenerated;
        private Long totalReports;
        private Double averagePeriodDays;
        private Long archivedCount;
        private Long failedCount;

        public Builder totalGenerated(Long totalGenerated) { this.totalGenerated = totalGenerated; return this; }
        public Builder totalReports(Long totalReports) { this.totalReports = totalReports; return this; }
        public Builder averagePeriodDays(Double averagePeriodDays) { this.averagePeriodDays = averagePeriodDays; return this; }
        public Builder archivedCount(Long archivedCount) { this.archivedCount = archivedCount; return this; }
        public Builder failedCount(Long failedCount) { this.failedCount = failedCount; return this; }

        public ReportAnalyticsDTO build() {
            return new ReportAnalyticsDTO(totalGenerated, totalReports, averagePeriodDays, archivedCount, failedCount);
        }
    }
}
