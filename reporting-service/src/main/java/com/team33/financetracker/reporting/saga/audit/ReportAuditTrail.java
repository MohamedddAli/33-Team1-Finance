package com.team33.financetracker.reporting.saga.audit;

import com.team33.financetracker.reporting.audit.ReportAuditEvent;
import com.team33.financetracker.reporting.audit.ReportAuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Thin, soft-dependency wrapper around the existing MongoDB
 * {@link ReportAuditRepository}. Spec §8.9 explicitly classifies the
 * audit-trail write as non-critical — a Mongo outage must never block the
 * saga, so every write is caught and logged at WARN. Centralising the
 * try/catch here keeps the saga listeners' control flow readable.
 *
 * <p>Action strings are stable so dashboards can filter on them:
 *   {@code SNAPSHOT_PENDING}, {@code SNAPSHOT_GENERATED},
 *   {@code SNAPSHOT_FAILED}, {@code SNAPSHOT_ARCHIVED},
 *   {@code ACCOUNT_STATUS_CHANGED}, {@code ACCOUNT_RATED},
 *   {@code ACCOUNT_STATS_UPDATED}.
 */
@Component
public class ReportAuditTrail {

    private static final Logger log = LoggerFactory.getLogger(ReportAuditTrail.class);

    private final ReportAuditRepository repository;

    public ReportAuditTrail(ReportAuditRepository repository) {
        this.repository = repository;
    }

    /**
     * Record a saga-snapshot lifecycle transition. {@code reportType} comes
     * straight off the SavedReport so the dashboard can group by template
     * family.
     */
    public void logSnapshotEvent(Long reportId,
                                 Long userId,
                                 String reportType,
                                 String action,
                                 String message,
                                 Long transactionId) {
        try {
            ReportAuditEvent entry = new ReportAuditEvent(
                    reportId, userId, reportType, action, message);
            if (transactionId != null) {
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("transactionId", transactionId);
                entry.setMetadata(metadata);
            }
            repository.save(entry);
        } catch (Exception e) {
            log.warn("Audit-trail write failed for report {} action {} — saga continues",
                    reportId, action, e);
        }
    }

    /**
     * Record an upstream account-domain event for enrichment. There is no
     * SavedReport at this point so {@code reportId} is null; consumers
     * filtering by report can ignore these entries, dashboards consuming the
     * full feed can correlate via {@code metadata.accountId}.
     */
    public void logAccountEvent(String action,
                                Long accountId,
                                Long userId,
                                String message,
                                Map<String, Object> extraMetadata) {
        try {
            ReportAuditEvent entry = new ReportAuditEvent(
                    null, userId, null, action, message);
            Map<String, Object> metadata = new HashMap<>();
            if (accountId != null) {
                metadata.put("accountId", accountId);
            }
            if (extraMetadata != null) {
                metadata.putAll(extraMetadata);
            }
            entry.setMetadata(metadata);
            repository.save(entry);
        } catch (Exception e) {
            log.warn("Audit-trail write failed for account event {} on account {}",
                    action, accountId, e);
        }
    }
}
