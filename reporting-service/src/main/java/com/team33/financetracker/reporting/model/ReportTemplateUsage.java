package com.team33.financetracker.reporting.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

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

    @Column(name = "pages_generated", nullable = false)
    private Double pagesGenerated;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saved_report_id", nullable = false)
    @JsonIgnoreProperties({"reportTemplateUsages"})
    private SavedReport savedReport;

    @ManyToOne(optional = false)
    @JoinColumn(name = "report_template_id", nullable = false)
    @JsonIgnoreProperties("reportTemplateUsages")
    private ReportTemplate reportTemplate;

    @PrePersist
    public void prePersist() {
        if (appliedAt == null) {
            appliedAt = LocalDateTime.now();
        }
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

    @PrePersist
    void prePersist() {
        if (appliedAt == null) {
            appliedAt = LocalDateTime.now();
        }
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
}