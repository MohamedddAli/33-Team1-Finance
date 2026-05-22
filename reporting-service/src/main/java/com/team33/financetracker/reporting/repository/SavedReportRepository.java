package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {

    List<SavedReport> findByReportType(ReportType reportType);

    List<SavedReport> findByStatus(ReportStatus status);

    List<SavedReport> findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    );

    @Query(value = "SELECT COUNT(*) FROM users WHERE id = :userId", nativeQuery = true)
    long countUserById(Long userId);
}
