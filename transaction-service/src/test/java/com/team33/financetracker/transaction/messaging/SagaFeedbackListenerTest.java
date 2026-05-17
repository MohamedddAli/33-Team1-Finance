package com.team33.financetracker.transaction.messaging;

import com.team33.financetracker.transaction.config.RabbitMQConfig;
import com.team33.financetracker.transaction.events.ReportSagaEventPayload;
import com.team33.financetracker.transaction.events.TransactionVoidedEvent;
import com.team33.financetracker.transaction.model.ProcessedEvent;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionCategory;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.repository.ProcessedEventRepository;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Covers spec §8.6 Scenario D (duplicate delivery) and the report.failed
 * compensation publish. The four saga-feedback transitions share the same
 * dedupe + atomic-UPDATE skeleton (Rules §16.11 + §16.12), so one happy and
 * one duplicate per transition is enough to assert the contract.
 */
@ExtendWith(MockitoExtension.class)
class SagaFeedbackListenerTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private ProcessedEventRepository processedEventRepository;
    @Mock private RabbitMQEventPublisher eventPublisher;

    private SagaFeedbackListener listener;

    @BeforeEach
    void setUp() {
        listener = new SagaFeedbackListener(
                transactionRepository, processedEventRepository, eventPublisher);
    }

    @Test
    void onReportInitiated_transitionsCompletingToReportPending() {
        ReportSagaEventPayload event = new ReportSagaEventPayload(
                99L, 1L, 10L, "CUSTOM", null);
        when(processedEventRepository.existsByRoutingKeyAndEventId(
                RabbitMQConfig.REPORT_INITIATED_ROUTING_KEY, "1")).thenReturn(false);
        when(transactionRepository.atomicTransitionStatus(
                1L, TransactionStatus.COMPLETING, TransactionStatus.REPORT_PENDING))
                .thenReturn(1);

        listener.onReportInitiated(event);

        verify(processedEventRepository).save(any(ProcessedEvent.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void onReportCompleted_duplicateDeliveryIsNoOp() {
        ReportSagaEventPayload event = new ReportSagaEventPayload(
                99L, 1L, 10L, "CUSTOM", null);
        when(processedEventRepository.existsByRoutingKeyAndEventId(
                RabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY, "1")).thenReturn(true);

        listener.onReportCompleted(event);

        verify(transactionRepository, never()).atomicTransitionStatus(any(), any(), any());
        verify(processedEventRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void onReportFailed_publishesTransactionVoidedWithPreviousStatus() {
        ReportSagaEventPayload event = new ReportSagaEventPayload(
                99L, 1L, 10L, "CUSTOM", "snapshot generation failed");
        Transaction txn = new Transaction();
        txn.setId(1L);
        txn.setUserId(10L);
        txn.setAccountId(100L);
        txn.setToAccountId(200L);
        txn.setCategory(TransactionCategory.FOOD);
        txn.setType(TransactionType.EXPENSE);
        txn.setAmount(500.0);

        when(processedEventRepository.existsByRoutingKeyAndEventId(
                RabbitMQConfig.REPORT_FAILED_ROUTING_KEY, "1")).thenReturn(false);
        when(transactionRepository.atomicTransitionStatus(
                1L, TransactionStatus.REPORT_PENDING, TransactionStatus.REPORT_FAILED))
                .thenReturn(1);
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(txn));

        listener.onReportFailed(event);

        ArgumentCaptor<TransactionVoidedEvent> captor =
                ArgumentCaptor.forClass(TransactionVoidedEvent.class);
        verify(eventPublisher).publish(
                eq(RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE),
                eq("transaction.voided"),
                captor.capture());
        TransactionVoidedEvent published = captor.getValue();
        assertThat(published.transactionId()).isEqualTo(1L);
        assertThat(published.previousStatus())
                .isEqualTo(TransactionStatus.REPORT_FAILED.name());
        assertThat(published.reason()).isEqualTo("report_failed");
        assertThat(published.toAccountId()).isEqualTo(200L);

        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    void onReportFailed_skipsPublishWhenTransitionNoOp() {
        ReportSagaEventPayload event = new ReportSagaEventPayload(
                99L, 1L, 10L, "CUSTOM", "boom");
        when(processedEventRepository.existsByRoutingKeyAndEventId(
                RabbitMQConfig.REPORT_FAILED_ROUTING_KEY, "1")).thenReturn(false);
        when(transactionRepository.atomicTransitionStatus(
                1L, TransactionStatus.REPORT_PENDING, TransactionStatus.REPORT_FAILED))
                .thenReturn(0);

        listener.onReportFailed(event);

        verify(transactionRepository, never()).findById(any());
        verifyNoInteractions(eventPublisher);
        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    void onReportReverted_dropsPayloadMissingTransactionId() {
        ReportSagaEventPayload event = new ReportSagaEventPayload(
                99L, null, 10L, "CUSTOM", null);

        listener.onReportReverted(event);

        verify(transactionRepository, never()).atomicTransitionStatus(any(), any(), any());
        verify(processedEventRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }
}
