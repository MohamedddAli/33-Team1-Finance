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
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
    public void onTransactionCompleted(TransactionCompletedEvent event, Message message) {
        try {
            putMessageMdc(message, SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY);
            putTransactionMdc(event);
            log.info("Consuming {} for reporting saga", SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY);
            handleTransactionCompleted(event);
            log.info("Processed {} for reporting saga", SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY);
        } catch (RuntimeException e) {
            log.error("Failed to process {} for reporting saga",
                    SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY, e);
            throw e;
        } finally {
            MDC.clear();
        }
    }

    public void onTransactionCompleted(TransactionCompletedEvent event) {
        onTransactionCompleted(event, null);
    }

    @Transactional
    @RabbitListener(
            queues = SagaRabbitMQConfig.TRANSACTION_VOIDED_QUEUE,
            containerFactory = SagaRabbitMQConfig.SAGA_LISTENER_CONTAINER_FACTORY)
    public void onTransactionVoided(TransactionVoidedEvent event, Message message) {
        try {
            putMessageMdc(message, SagaRabbitMQConfig.TRANSACTION_VOIDED_ROUTING_KEY);
            putTransactionMdc(event);
            log.info("Consuming {} for reporting saga", SagaRabbitMQConfig.TRANSACTION_VOIDED_ROUTING_KEY);
            handleTransactionVoided(event);
            log.info("Processed {} for reporting saga", SagaRabbitMQConfig.TRANSACTION_VOIDED_ROUTING_KEY);
        } catch (RuntimeException e) {
            log.error("Failed to process {} for reporting saga",
                    SagaRabbitMQConfig.TRANSACTION_VOIDED_ROUTING_KEY, e);
            throw e;
        } finally {
            MDC.clear();
        }
    }

    public void onTransactionVoided(TransactionVoidedEvent event) {
        onTransactionVoided(event, null);
    }

    private void handleTransactionCompleted(TransactionCompletedEvent event) {
        if (event == null || event.transactionId() == null) {
            log.warn("Dropping transaction.completed - missing transactionId");
            return;
        }
        if (!recordProcessed(SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY, event.transactionId())) {
            log.debug("transaction.completed for txn {} already processed", event.transactionId());
            return;
        }

        try {
            log.info("Feign call to user-service.getUserProfile starting for userId={}", event.userId());
            userServiceClient.getUserProfile(event.userId());
            log.info("Feign call to user-service.getUserProfile succeeded for userId={}", event.userId());
        } catch (FeignException e) {
            log.error("Feign call to user-service.getUserProfile failed for saga snapshot of txn {}",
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
        report.setName("Saga Snapshot - Txn#" + event.transactionId());

        Map<String, Object> reportConfig = new HashMap<>();
        reportConfig.put("snapshotKind", "audit");
        reportConfig.put("transactionId", event.transactionId());
        reportConfig.put("category", event.category());
        reportConfig.put("amount", event.amount());
        report.setReportConfig(reportConfig);

        SavedReport saved = savedReportRepository.save(report);
        MDC.put("reportId", String.valueOf(saved.getId()));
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
            int rows = savedReportRepository.atomicTransitionStatus(
                    saved.getId(), ReportStatus.PENDING, ReportStatus.GENERATED);
            if (rows == 0) {
                log.debug("Report {} no longer PENDING", saved.getId());
                return;
            }
            auditTrail.logSnapshotEvent(saved.getId(), event.userId(),
                    ReportType.CUSTOM.name(), "SNAPSHOT_GENERATED",
                    "Saga snapshot generated successfully", event.transactionId());

            sagaEventPublisher.publish(
                    SagaRabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY,
                    new ReportCompletedEvent(saved.getId(), event.transactionId(), event.userId(), ReportType.CUSTOM.name()));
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
                    new ReportFailedEvent(saved.getId(), event.transactionId(), event.userId(), e.getMessage()));
        }
    }

    private void handleTransactionVoided(TransactionVoidedEvent event) {
        if (event == null || event.transactionId() == null) {
            log.warn("Dropping transaction.voided - missing transactionId");
            return;
        }
        if (!recordProcessed(SagaRabbitMQConfig.TRANSACTION_VOIDED_ROUTING_KEY, event.transactionId())) {
            log.debug("transaction.voided for txn {} already processed", event.transactionId());
            return;
        }

        Optional<SavedReport> maybeReport = savedReportRepository.findByTransactionId(event.transactionId());
        if (maybeReport.isEmpty()) {
            log.debug("No saga snapshot for txn {} - voided pre-saga", event.transactionId());
            return;
        }

        SavedReport report = maybeReport.get();
        MDC.put("reportId", String.valueOf(report.getId()));
        int rows = savedReportRepository.atomicTransitionStatus(
                report.getId(), ReportStatus.GENERATED, ReportStatus.ARCHIVED);
        if (rows == 0) {
            log.debug("Report {} not in GENERATED state - skipping archive", report.getId());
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

    private void putMessageMdc(Message message, String routingKey) {
        if (message != null) {
            Object correlationId = message.getMessageProperties().getHeaders().get("X-Correlation-ID");
            if (correlationId == null) {
                correlationId = message.getMessageProperties().getCorrelationId();
            }
            if (correlationId != null) {
                MDC.put("correlationId", String.valueOf(correlationId));
            }
        }
        MDC.put("routingKey", routingKey);
    }

    private void putTransactionMdc(TransactionCompletedEvent event) {
        if (event == null) {
            return;
        }
        if (event.transactionId() != null) {
            MDC.put("transactionId", String.valueOf(event.transactionId()));
        }
        if (event.userId() != null) {
            MDC.put("userId", String.valueOf(event.userId()));
        }
    }

    private void putTransactionMdc(TransactionVoidedEvent event) {
        if (event == null) {
            return;
        }
        if (event.transactionId() != null) {
            MDC.put("transactionId", String.valueOf(event.transactionId()));
        }
        if (event.userId() != null) {
            MDC.put("userId", String.valueOf(event.userId()));
        }
    }
}
