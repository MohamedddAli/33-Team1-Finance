package com.team33.financetracker.reporting.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "saved_reports")
public class SavedReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false)
    private ReportType reportType;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "report_config", columnDefinition = "jsonb")
    private Map<String, Object> reportConfig = new HashMap<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @JsonIgnore
    @OneToMany(mappedBy = "savedReport", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ReportTemplateUsage> reportTemplateUsages = new ArrayList<>();

    public SavedReport() {
    }

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (reportConfig == null) {
            reportConfig = new HashMap<>();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public ReportType getReportType() {
        return reportType;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public Map<String, Object> getReportConfig() {
        return reportConfig;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<ReportTemplateUsage> getReportTemplateUsages() {
        return reportTemplateUsages;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setReportType(ReportType reportType) {
        this.reportType = reportType;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public void setReportConfig(Map<String, Object> reportConfig) {
        this.reportConfig = reportConfig;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setReportTemplateUsages(List<ReportTemplateUsage> reportTemplateUsages) {
        this.reportTemplateUsages = reportTemplateUsages;
    }
}