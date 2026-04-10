package com.team33.financetracker.reporting.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "report_template_usages",
        uniqueConstraints = @UniqueConstraint(columnNames = {"saved_report_id", "report_template_id"})
)
public class ReportTemplateUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "saved_report_id", nullable = false)
    @JsonIgnoreProperties("reportTemplateUsages")
    private SavedReport savedReport;

    @ManyToOne(optional = false)
    @JoinColumn(name = "report_template_id", nullable = false)
    @JsonIgnoreProperties("reportTemplateUsages")
    private ReportTemplate reportTemplate;

    @Column(name = "pages_generated", nullable = false, precision = 10, scale = 1)
    private BigDecimal pagesGenerated;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt;

    @PrePersist
    void prePersist() {
        if (appliedAt == null) {
            appliedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public SavedReport getSavedReport() { return savedReport; }
    public void setSavedReport(SavedReport savedReport) { this.savedReport = savedReport; }
    public ReportTemplate getReportTemplate() { return reportTemplate; }
    public void setReportTemplate(ReportTemplate reportTemplate) { this.reportTemplate = reportTemplate; }
    public BigDecimal getPagesGenerated() { return pagesGenerated; }
    public void setPagesGenerated(BigDecimal pagesGenerated) { this.pagesGenerated = pagesGenerated; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
}