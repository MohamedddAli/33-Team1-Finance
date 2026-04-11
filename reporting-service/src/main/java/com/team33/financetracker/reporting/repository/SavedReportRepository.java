package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {

    @Query(value = """
            SELECT COUNT(*)
            FROM users
            WHERE id = :userId
            """, nativeQuery = true)
    long countUserById(@Param("userId") Long userId);

    @Query(value = """
            SELECT COUNT(*)
            FROM saved_reports
            WHERE user_id = :userId
            """, nativeQuery = true)
    long countAllReportsByUserId(@Param("userId") Long userId);

    @Query(value = """
            SELECT report_type, COUNT(*)
            FROM saved_reports
            WHERE user_id = :userId
              AND status = 'GENERATED'
            GROUP BY report_type
            """, nativeQuery = true)
    List<Object[]> getGeneratedReportCountsGroupedByType(@Param("userId") Long userId);
}