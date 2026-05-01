package com.team33.financetracker.reporting.audit;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface ReportAuditRepository extends MongoRepository<ReportAuditEvent, String> {

    List<ReportAuditEvent> findByUserIdOrderByTimestampDesc(Long userId);

    List<ReportAuditEvent> findByReportIdOrderByTimestampDesc(Long reportId);

    List<ReportAuditEvent> findByActionOrderByTimestampDesc(String action);

    // S5-F11: fetch events in date range with specific actions only
    @Query("{ 'timestamp': { $gte: ?0, $lte: ?1 }, 'action': { $in: ?2 } }")
    List<ReportAuditEvent> findByTimestampBetweenAndActionIn(
            LocalDateTime start,
            LocalDateTime end,
            List<String> actions
    );

    // S5-F10 / S5-F11: fetch ALL events in date range (for ANALYTICS_VIEWED logging check)
    @Query("{ 'timestamp': { $gte: ?0, $lte: ?1 } }")
    List<ReportAuditEvent> findByTimestampBetween(
            LocalDateTime start,
            LocalDateTime end
    );
}