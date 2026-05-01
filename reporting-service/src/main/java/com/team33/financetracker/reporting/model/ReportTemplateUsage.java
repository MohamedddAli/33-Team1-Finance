package com.team33.financetracker.reporting.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "report_template_usages")
public class ReportTemplateUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pages_generated", nullable = false)
    private Double pagesGenerated;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saved_report_id", nullable = false)
    @JsonIgnoreProperties({"reportTemplateUsages"})
    private SavedReport savedReport;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_template_id", nullable = false)
    @JsonIgnoreProperties({"reportTemplateUsages"})
    private ReportTemplate reportTemplate;

    public ReportTemplateUsage() {
    }

    public Long getId() {
        return id;
    }

    public Double getPagesGenerated() {
        return pagesGenerated;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public SavedReport getSavedReport() {
        return savedReport;
    }

    public ReportTemplate getReportTemplate() {
        return reportTemplate;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setPagesGenerated(Double pagesGenerated) {
        this.pagesGenerated = pagesGenerated;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public void setSavedReport(SavedReport savedReport) {
        this.savedReport = savedReport;
    }

    public void setReportTemplate(ReportTemplate reportTemplate) {
        this.reportTemplate = reportTemplate;
    }
}