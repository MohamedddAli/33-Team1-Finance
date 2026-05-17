package com.team33.financetracker.transaction.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Shape of the saga-feedback events S3 consumes from S5's {@code report.events}
 * exchange. Spec §8.7 defines the saga routing keys (report.initiated,
 * report.completed, report.failed, report.reverted) and §8.9 shows the publisher
 * sending records that carry both a {@code reportId} (S5's row id) and a
 * {@code transactionId} (the saga correlation key on S3's side). Unknown fields
 * are tolerated so S5 may evolve the payload independently.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReportSagaEventPayload(
        Long reportId,
        Long transactionId,
        Long userId,
        String reportType,
        String errorMessage) {}
