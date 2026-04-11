//This is only a placeholder for compilation purposes.
//This is only a placeholder for compilation purposes.
//This is only a placeholder for compilation purposes.

package com.team33.financetracker.reporting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "report_template_usages")
public class ReportTemplateUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private SavedReport savedReport;

    public ReportTemplateUsage() {
    }

    public Long getId() {
        return id;
    }

    public SavedReport getSavedReport() {
        return savedReport;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSavedReport(SavedReport savedReport) {
        this.savedReport = savedReport;
    }
}