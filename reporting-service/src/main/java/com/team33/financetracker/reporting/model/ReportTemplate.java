package com.team33.financetracker.reporting.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "report_templates")
public class ReportTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "template_type", nullable = false)
    private String templateType;

    @Column(name = "max_pages", nullable = false)
    private Double maxPages;

    @Column(name = "max_uses", nullable = false)
    private Integer maxUses;

    @Column(name = "current_uses")
    private Integer currentUses = 0;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(nullable = false)
    private Boolean active = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata = new HashMap<>();

    @JsonIgnore
    @OneToMany(mappedBy = "reportTemplate", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ReportTemplateUsage> reportTemplateUsages = new ArrayList<>();

    public ReportTemplate() {
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getTemplateType() {
        return templateType;
    }

    public Double getMaxPages() {
        return maxPages;
    }

    public Integer getMaxUses() {
        return maxUses;
    }

    public Integer getCurrentUses() {
        return currentUses;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public Boolean getActive() {
        return active;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public List<ReportTemplateUsage> getReportTemplateUsages() {
        return reportTemplateUsages;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setTemplateType(String templateType) {
        this.templateType = templateType;
    }

    public void setMaxPages(Double maxPages) {
        this.maxPages = maxPages;
    }

    public void setMaxUses(Integer maxUses) {
        this.maxUses = maxUses;
    }

    public void setCurrentUses(Integer currentUses) {
        this.currentUses = currentUses;
    }

    public void setExpiryDate(LocalDateTime expiryDate) {
        this.expiryDate = expiryDate;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public void setReportTemplateUsages(List<ReportTemplateUsage> reportTemplateUsages) {
        this.reportTemplateUsages = reportTemplateUsages;
    }
}