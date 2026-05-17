package com.team33.financetracker.transaction.messaging;

import com.team33.financetracker.transaction.config.RabbitMQConfig;
import com.team33.financetracker.transaction.events.ReportSagaEventPayload;
import com.team33.financetracker.transaction.events.TransactionVoidedEvent;
import com.team33.financetracker.transaction.model.ProcessedEvent;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.repository.ProcessedEventRepository;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saga-feedback consumers (spec §8.7). Each queue is bound to one routing key
 * on the {@code report.events} exchange and applies the state transition
 * required when S5 advances the saga.
 * <p>
 * Every method follows the same two-step contract:
 *   1. Rule §16.12 — dedupe on (routingKey, transactionId). Duplicates ACK without effect.
 *   2. Rule §16.11 — apply the transition via an atomic state-conditional UPDATE.
 *      A row-count of 0 means the transaction is no longer in the expected state
 *      (likely already transitioned by an earlier delivery); we ACK silently.
 */
@Component
public class SagaFeedbackListener {

    private static final Logger log = LoggerFactory.getLogger(SagaFeedbackListener.class);

    private final TransactionRepository transactionRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final RabbitMQEventPublisher eventPublisher;

    public SagaFeedbackListener(TransactionRepository transactionRepository,
                                ProcessedEventRepository processedEventRepository,
                                RabbitMQEventPublisher eventPublisher) {
        this.transactionRepository = transactionRepository;
        this.processedEventRepository = processedEventRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.REPORT_INITIATED_QUEUE)
    public void onReportInitiated(ReportSagaEventPayload event, Message message) {
        withMdc(message, RabbitMQConfig.REPORT_INITIATED_ROUTING_KEY, event, () ->
                applyTransition(
                        RabbitMQConfig.REPORT_INITIATED_ROUTING_KEY,
                        event,
                        TransactionStatus.COMPLETING,
                        TransactionStatus.REPORT_PENDING));
    }

    public void onReportInitiated(ReportSagaEventPayload event) {
        onReportInitiated(event, null);
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.REPORT_COMPLETED_QUEUE)
    public void onReportCompleted(ReportSagaEventPayload event, Message message) {
        withMdc(message, RabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY, event, () ->
                applyTransition(
                        RabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY,
                        event,
                        TransactionStatus.REPORT_PENDING,
                        TransactionStatus.REPORTED));
    }

    public void onReportCompleted(ReportSagaEventPayload event) {
        onReportCompleted(event, null);
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.REPORT_FAILED_QUEUE)
    public void onReportFailed(ReportSagaEventPayload event, Message message) {
        withMdc(message, RabbitMQConfig.REPORT_FAILED_ROUTING_KEY, event, () -> {
        if (!dedupePassed(RabbitMQConfig.REPORT_FAILED_ROUTING_KEY, event)) return;

        log.info("Saga transitioning transactionId={} from {} to {}",
                event.transactionId(), TransactionStatus.REPORT_PENDING, TransactionStatus.REPORT_FAILED);
        int rows = transactionRepository.atomicTransitionStatus(
                event.transactionId(),
                TransactionStatus.REPORT_PENDING,
                TransactionStatus.REPORT_FAILED);
        if (rows == 0) {
            log.warn("report.failed for txn {} skipped — not in REPORT_PENDING",
                    event.transactionId());
            recordProcessed(RabbitMQConfig.REPORT_FAILED_ROUTING_KEY, event);
            return;
        }

        Transaction txn = transactionRepository.findById(event.transactionId()).orElseThrow();
        eventPublisher.publish(
                RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE,
                "transaction.voided",
                new TransactionVoidedEvent(
                        txn.getId(),
                        txn.getUserId(),
                        txn.getAccountId(),
                        txn.getToAccountId(),
                        txn.getCategory() != null ? txn.getCategory().name() : null,
                        txn.getType() != null ? txn.getType().name() : null,
                        txn.getAmount(),
                        TransactionStatus.REPORT_FAILED.name(),
                        "report_failed"));

        recordProcessed(RabbitMQConfig.REPORT_FAILED_ROUTING_KEY, event);
        });
    }

    public void onReportFailed(ReportSagaEventPayload event) {
        onReportFailed(event, null);
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.REPORT_REVERTED_QUEUE)
    public void onReportReverted(ReportSagaEventPayload event, Message message) {
        withMdc(message, RabbitMQConfig.REPORT_REVERTED_ROUTING_KEY, event, () ->
                applyTransition(
                        RabbitMQConfig.REPORT_REVERTED_ROUTING_KEY,
                        event,
                        TransactionStatus.REPORT_FAILED,
                        TransactionStatus.REVERTED));
    }

    public void onReportReverted(ReportSagaEventPayload event) {
        onReportReverted(event, null);
    }

    private void applyTransition(String routingKey,
                                 ReportSagaEventPayload event,
                                 TransactionStatus expected,
                                 TransactionStatus next) {
        if (!dedupePassed(routingKey, event)) return;

        log.info("Saga transitioning transactionId={} from {} to {}",
                event.transactionId(), expected, next);
        int rows = transactionRepository.atomicTransitionStatus(
                event.transactionId(), expected, next);
        if (rows == 0) {
            log.debug("{} for txn {} no-op — current status is not {}",
                    routingKey, event.transactionId(), expected);
        }
        recordProcessed(routingKey, event);
    }

    private boolean dedupePassed(String routingKey, ReportSagaEventPayload event) {
        if (event == null || event.transactionId() == null) {
            log.warn("Dropping {} — missing transactionId in saga payload", routingKey);
            return false;
        }
        if (processedEventRepository.existsByRoutingKeyAndEventId(
                routingKey, String.valueOf(event.transactionId()))) {
            log.debug("{} for txn {} already processed — skipping",
                    routingKey, event.transactionId());
            return false;
        }
        return true;
    }

    private void recordProcessed(String routingKey, ReportSagaEventPayload event) {
        processedEventRepository.save(new ProcessedEvent(
                routingKey, String.valueOf(event.transactionId())));
    }

    private void withMdc(Message message, String routingKey, ReportSagaEventPayload event, Runnable action) {
        try {
            putMessageMdc(message, routingKey);
            if (event != null) {
                putEventMdc(event);
            }
            log.info("Consuming {} for transaction saga feedback", routingKey);
            action.run();
            log.info("Processed {} for transaction saga feedback", routingKey);
        } catch (RuntimeException e) {
            log.error("Failed to process {} for transaction saga feedback", routingKey, e);
            throw e;
        } finally {
            MDC.clear();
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

    private void putEventMdc(ReportSagaEventPayload event) {
        if (event.transactionId() != null) {
            MDC.put("transactionId", String.valueOf(event.transactionId()));
        }
        if (event.reportId() != null) {
            MDC.put("reportId", String.valueOf(event.reportId()));
        }
        if (event.userId() != null) {
            MDC.put("userId", String.valueOf(event.userId()));
        }
    }
}
