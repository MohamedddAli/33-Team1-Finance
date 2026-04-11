package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.SavedReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {

    List<SavedReport> findByReportType(ReportType reportType);

    List<SavedReport> findByStatus(SavedReportStatus status);

    List<SavedReport> findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
            ReportType reportType,
            LocalDate periodStart,
            LocalDate periodEnd
    );
}