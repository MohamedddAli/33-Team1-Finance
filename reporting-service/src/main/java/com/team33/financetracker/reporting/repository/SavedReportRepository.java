package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {

    // 🔍 Search Methods
    List<SavedReport> findByReportType(ReportType reportType);

    List<SavedReport> findByStatus(SavedReport.Status status);

    List<SavedReport> findByReportTypeAndPeriodStartBetween(
            ReportType reportType,
            LocalDate periodStart,
            LocalDate periodEnd
    );

    // 📊 Analytics Query
    @Query(value = """
            SELECT
                COUNT(*) AS total_reports,
                COALESCE(AVG(CASE
                    WHEN status = 'GENERATED' THEN period_days
                    ELSE NULL
                END), 0) AS average_period_days,
                COALESCE(SUM(CASE WHEN status = 'ARCHIVED' THEN 1 ELSE 0 END), 0) AS archived_count,
                COALESCE(SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failed_count
            FROM saved_reports
            WHERE created_at >= :startDate
            AND created_at <= :endDate
            """, nativeQuery = true)
    List<Object[]> getReportAnalyticsByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}