package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.ReportTemplateUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportTemplateUsageRepository extends JpaRepository<ReportTemplateUsage, Long> {
    boolean existsBySavedReportIdAndReportTemplateId(Long savedReportId, Long reportTemplateId);
    List<ReportTemplateUsage> findBySavedReportIdOrderByAppliedAtAsc(Long savedReportId);
}