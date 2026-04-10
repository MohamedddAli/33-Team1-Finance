package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {

    @Query(value = """
            SELECT
                COALESCE(SUM(CASE WHEN status = 'GENERATED' THEN 1 ELSE 0 END), 0) AS total_generated,
                COUNT(*) AS total_reports,
                COALESCE(AVG(CASE
                    WHEN status = 'GENERATED' THEN (period_end::date - period_start::date)
                    ELSE NULL
                END), 0) AS average_period_days,
                COALESCE(SUM(CASE WHEN status = 'ARCHIVED' THEN 1 ELSE 0 END), 0) AS archived_count,
                COALESCE(SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failed_count
            FROM saved_reports
            WHERE created_at >= :startDate
              AND created_at < (CAST(:endDate AS DATE) + 1)
            """, nativeQuery = true)
    List<Object[]> getReportAnalyticsByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}