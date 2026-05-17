package com.team33.financetracker.reporting.saga.messaging;

import com.team33.financetracker.reporting.client.UserServiceClient;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.saga.audit.ReportAuditTrail;
import com.team33.financetracker.reporting.saga.config.SagaRabbitMQConfig;
import com.team33.financetracker.reporting.saga.events.ReportCompletedEvent;
import com.team33.financetracker.reporting.saga.events.ReportFailedEvent;
import com.team33.financetracker.reporting.saga.events.ReportInitiatedEvent;
import com.team33.financetracker.reporting.saga.events.ReportRevertedEvent;
import com.team33.financetracker.reporting.saga.events.TransactionCompletedEvent;
import com.team33.financetracker.reporting.saga.events.TransactionVoidedEvent;
import com.team33.financetracker.reporting.saga.model.ProcessedEvent;
import com.team33.financetracker.reporting.saga.repository.ProcessedEventRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Drives the choreography saga from S5's side (spec §8.9). One listener per
 * routing key, both anchored on the qualified saga listener-container factory
 * so deserialization goes through Jackson without affecting the existing
 * reporting consumer.
 *
 * <p>Every flow follows the same skeleton: dedupe on (routingKey, transactionId)
 * (Rule §16.12), apply the state mutation via an atomic state-conditional
 * UPDATE on SavedReport (Rule §16.11), then publish the next saga event.
 *
 * <p>{@code reporting.saga.simulate-failure} flips the snapshot-generation
 * step into a deterministic failure for Scenario B test coverage; it has no
 * effect at default config.
 */
@Component
public class TransactionSagaListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionSagaListener.class);

    private final SavedReportRepository savedReportRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final UserServiceClient userServiceClient;
    private final SagaEventPublisher sagaEventPublisher;
    private final ReportAuditTrail auditTrail;
    private final boolean simulateFailure;

    public TransactionSagaListener(SavedReportRepository savedReportRepository,
                                   ProcessedEventRepository processedEventRepository,
                                   UserServiceClient userServiceClient,
                                   SagaEventPublisher sagaEventPublisher,
                                   ReportAuditTrail auditTrail,
                                   @Value("${reporting.saga.simulate-failure:false}") boolean simulateFailure) {
        this.savedReportRepository = savedReportRepository;
        this.processedEventRepository = processedEventRepository;
        this.userServiceClient = userServiceClient;
        this.sagaEventPublisher = sagaEventPublisher;
        this.auditTrail = auditTrail;
        this.simulateFailure = simulateFailure;
    }

    @Transactional
    @RabbitListener(
            queues = SagaRabbitMQConfig.TRANSACTION_COMPLETED_QUEUE,
            containerFactory = SagaRabbitMQConfig.SAGA_LISTENER_CONTAINER_FACTORY)
    public void onTransactionCompleted(TransactionCompletedEvent event) {
        if (event == null || event.transactionId() == null) {
            log.warn("Dropping transaction.completed — missing transactionId");
            return;
        }
        if (!recordProcessed(SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY,
                             event.transactionId())) {
            log.debug("transaction.completed for txn {} already processed",
                    event.transactionId());
            return;
        }

        // Feign call to S1 for user profile (spec §8.9 step 2). Failure here
        // bubbles out so Spring AMQP retries; eventually the message reaches
        // the DLQ per §8.10 and the saga stalls until an operator intervenes.
        try {
            userServiceClient.getUserProfile(event.userId());
        } catch (FeignException e) {
            log.error("Failed to fetch user profile for saga snapshot of txn {}",
                    event.transactionId(), e);
            throw e;
        }

        SavedReport report = new SavedReport();
        report.setUserId(event.userId());
        report.setReportType(ReportType.CUSTOM);
        report.setStatus(ReportStatus.PENDING);
        LocalDate snapshotDate = event.completedAt() != null
                ? event.completedAt().toLocalDate()
                : LocalDate.now();
        report.setPeriodStart(snapshotDate);
        report.setPeriodEnd(snapshotDate);
        report.setName("Saga Snapshot — Txn#" + event.transactionId());

        Map<String, Object> reportConfig = new HashMap<>();
        reportConfig.put("snapshotKind", "audit");
        reportConfig.put("transactionId", event.transactionId());
        reportConfig.put("category", event.category());
        reportConfig.put("amount", event.amount());
        report.setReportConfig(reportConfig);

        SavedReport saved = savedReportRepository.save(report);
        auditTrail.logSnapshotEvent(saved.getId(), event.userId(),
                ReportType.CUSTOM.name(), "SNAPSHOT_PENDING",
                "Saga snapshot created", event.transactionId());

        sagaEventPublisher.publish(
                SagaRabbitMQConfig.REPORT_INITIATED_ROUTING_KEY,
                new ReportInitiatedEvent(saved.getId(), event.transactionId(), event.userId()));

        try {
            if (simulateFailure) {
                throw new IllegalStateException("Simulated snapshot generation failure");
            }
            // Real snapshot work would write more keys into reportConfig here —
            // current scope is the choreography contract, not the report body.

            int rows = savedReportRepository.atomicTransitionStatus(
                    saved.getId(), ReportStatus.PENDING, ReportStatus.GENERATED);
            if (rows == 0) {
                log.debug("Report {} no longer PENDING (likely archived by concurrent void)",
                        saved.getId());
                return;
            }

            auditTrail.logSnapshotEvent(saved.getId(), event.userId(),
                    ReportType.CUSTOM.name(), "SNAPSHOT_GENERATED",
                    "Saga snapshot generated successfully", event.transactionId());

            sagaEventPublisher.publish(
                    SagaRabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY,
                    new ReportCompletedEvent(saved.getId(), event.transactionId(),
                            event.userId(), ReportType.CUSTOM.name()));
        } catch (Exception e) {
            log.error("Snapshot generation failed for txn {}", event.transactionId(), e);
            savedReportRepository.atomicTransitionStatus(
                    saved.getId(), ReportStatus.PENDING, ReportStatus.FAILED);
            auditTrail.logSnapshotEvent(saved.getId(), event.userId(),
                    ReportType.CUSTOM.name(), "SNAPSHOT_FAILED",
                    "Snapshot generation failed: " + e.getMessage(),
                    event.transactionId());
            sagaEventPublisher.publish(
                    SagaRabbitMQConfig.REPORT_FAILED_ROUTING_KEY,
                    new ReportFailedEvent(saved.getId(), event.transactionId(),
                            event.userId(), e.getMessage()));
        }
    }

    @Transactional
    @RabbitListener(
            queues = SagaRabbitMQConfig.TRANSACTION_VOIDED_QUEUE,
            containerFactory = SagaRabbitMQConfig.SAGA_LISTENER_CONTAINER_FACTORY)
    public void onTransactionVoided(TransactionVoidedEvent event) {
        if (event == null || event.transactionId() == null) {
            log.warn("Dropping transaction.voided — missing transactionId");
            return;
        }
        if (!recordProcessed(SagaRabbitMQConfig.TRANSACTION_VOIDED_ROUTING_KEY,
                             event.transactionId())) {
            log.debug("transaction.voided for txn {} already processed",
                    event.transactionId());
            return;
        }

        Optional<SavedReport> maybeReport =
                savedReportRepository.findByTransactionId(event.transactionId());
        if (maybeReport.isEmpty()) {
            // Transaction voided before any saga snapshot was created — nothing
            // to archive, and S3 isn't expecting report.reverted for this txn.
            log.debug("No saga snapshot for txn {} — voided pre-saga", event.transactionId());
            return;
        }

        SavedReport report = maybeReport.get();
        int rows = savedReportRepository.atomicTransitionStatus(
                report.getId(), ReportStatus.GENERATED, ReportStatus.ARCHIVED);
        if (rows == 0) {
            log.debug("Report {} not in GENERATED state — skipping archive", report.getId());
            return;
        }

        auditTrail.logSnapshotEvent(report.getId(), event.userId(),
                report.getReportType() == null ? null : report.getReportType().name(),
                "SNAPSHOT_ARCHIVED",
                "Archived due to transaction void: " + event.reason(),
                event.transactionId());

        sagaEventPublisher.publish(
                SagaRabbitMQConfig.REPORT_REVERTED_ROUTING_KEY,
                new ReportRevertedEvent(report.getId(), event.transactionId(), event.userId()));
    }

    /**
     * @return {@code true} if this delivery is the first one for the
     *         (routingKey, transactionId) pair, {@code false} on a duplicate.
     *         A unique-constraint violation race collapses to the duplicate
     *         branch so we never double-apply the mutation.
     */
    private boolean recordProcessed(String routingKey, Long transactionId) {
        String eventId = String.valueOf(transactionId);
        if (processedEventRepository.existsByRoutingKeyAndEventId(routingKey, eventId)) {
            return false;
        }
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(routingKey, eventId));
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }
}
