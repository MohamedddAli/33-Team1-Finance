package com.team33.financetracker.reporting.repository;

import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {

    List<SavedReport> findByReportType(ReportType reportType);

    List<SavedReport> findByStatus(ReportStatus status);

    List<SavedReport> findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    );

    // ── Saga lookups & atomic UPDATEs (spec §8.9 + §16.11) ───────────────────
    // The saga snapshot row stores the originating transactionId inside the
    // report_config JSONB so transaction.voided can find it for archival.
    @Query(value = "SELECT * FROM saved_reports " +
                   "WHERE report_config ->> 'transactionId' = CAST(:transactionId AS text) " +
                   "ORDER BY id DESC LIMIT 1",
           nativeQuery = true)
    Optional<SavedReport> findByTransactionId(@Param("transactionId") Long transactionId);

    // flushAutomatically: forces Hibernate to flush the just-saved SavedReport
    //   row to the DB before this UPDATE runs (otherwise the row may be still
    //   pending in the session and the UPDATE returns 0).
    // clearAutomatically: clears the persistence-context cache after the
    //   UPDATE so subsequent reads of the same id reflect the new status.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE SavedReport r SET r.status = :next " +
           "WHERE r.id = :id AND r.status = :expected")
    int atomicTransitionStatus(@Param("id") Long id,
                               @Param("expected") ReportStatus expected,
                               @Param("next") ReportStatus next);
}