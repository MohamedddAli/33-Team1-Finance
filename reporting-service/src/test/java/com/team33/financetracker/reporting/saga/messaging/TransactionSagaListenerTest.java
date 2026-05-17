package com.team33.financetracker.reporting.saga.messaging;

import com.team33.financetracker.reporting.client.UserServiceClient;
import com.team33.financetracker.reporting.model.ReportStatus;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Covers the four S5 saga flows defined in spec §8.6:
 *   - Scenario A success cascade (transaction.completed → GENERATED → report.completed)
 *   - Scenario B failure cascade (simulated snapshot failure → report.failed)
 *   - Scenario C compensation (transaction.voided archives a generated snapshot)
 *   - Scenario D duplicate delivery (dedupe returns false, no second mutation)
 */
@ExtendWith(MockitoExtension.class)
class TransactionSagaListenerTest {

    @Mock private SavedReportRepository savedReportRepository;
    @Mock private ProcessedEventRepository processedEventRepository;
    @Mock private UserServiceClient userServiceClient;
    @Mock private SagaEventPublisher sagaEventPublisher;
    @Mock private ReportAuditTrail auditTrail;

    private TransactionSagaListener listener(boolean simulateFailure) {
        return new TransactionSagaListener(
                savedReportRepository,
                processedEventRepository,
                userServiceClient,
                sagaEventPublisher,
                auditTrail,
                simulateFailure);
    }

    @Test
    void onTransactionCompleted_scenarioA_publishesInitiatedThenCompleted() {
        TransactionCompletedEvent event = new TransactionCompletedEvent(
                1L, 10L, 100L, "FOOD", "EXPENSE", 500.0, LocalDateTime.now());

        when(userServiceClient.getUserProfile(10L))
                .thenReturn(Map.of("id", 10L, "name", "alice"));
        when(savedReportRepository.save(any(SavedReport.class)))
                .thenAnswer(inv -> {
                    SavedReport r = inv.getArgument(0);
                    r.setId(99L);
                    return r;
                });
        when(savedReportRepository.atomicTransitionStatus(
                eq(99L), eq(ReportStatus.PENDING), eq(ReportStatus.GENERATED)))
                .thenReturn(1);

        listener(false).onTransactionCompleted(event);

        ArgumentCaptor<SavedReport> reportCaptor = ArgumentCaptor.forClass(SavedReport.class);
        verify(savedReportRepository).save(reportCaptor.capture());
        SavedReport saved = reportCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.PENDING);
        assertThat(saved.getUserId()).isEqualTo(10L);
        assertThat(saved.getReportConfig()).containsEntry("transactionId", 1L);

        verify(sagaEventPublisher).publish(
                eq(SagaRabbitMQConfig.REPORT_INITIATED_ROUTING_KEY),
                any(ReportInitiatedEvent.class));
        verify(sagaEventPublisher).publish(
                eq(SagaRabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY),
                any(ReportCompletedEvent.class));
        verify(sagaEventPublisher, never()).publish(
                eq(SagaRabbitMQConfig.REPORT_FAILED_ROUTING_KEY), any());

        // Audit trail records both PENDING creation and GENERATED transition.
        verify(auditTrail).logSnapshotEvent(
                eq(99L), eq(10L), any(), eq("SNAPSHOT_PENDING"), any(), eq(1L));
        verify(auditTrail).logSnapshotEvent(
                eq(99L), eq(10L), any(), eq("SNAPSHOT_GENERATED"), any(), eq(1L));
    }

    @Test
    void onTransactionCompleted_scenarioB_simulatedFailurePublishesReportFailed() {
        TransactionCompletedEvent event = new TransactionCompletedEvent(
                2L, 10L, 100L, "FOOD", "EXPENSE", 500.0, LocalDateTime.now());

        when(userServiceClient.getUserProfile(10L))
                .thenReturn(Map.of("id", 10L));
        when(savedReportRepository.save(any(SavedReport.class)))
                .thenAnswer(inv -> {
                    SavedReport r = inv.getArgument(0);
                    r.setId(77L);
                    return r;
                });

        listener(true).onTransactionCompleted(event);

        verify(sagaEventPublisher).publish(
                eq(SagaRabbitMQConfig.REPORT_INITIATED_ROUTING_KEY),
                any(ReportInitiatedEvent.class));
        verify(savedReportRepository).atomicTransitionStatus(
                eq(77L), eq(ReportStatus.PENDING), eq(ReportStatus.FAILED));

        ArgumentCaptor<ReportFailedEvent> failedCaptor =
                ArgumentCaptor.forClass(ReportFailedEvent.class);
        verify(sagaEventPublisher).publish(
                eq(SagaRabbitMQConfig.REPORT_FAILED_ROUTING_KEY), failedCaptor.capture());
        assertThat(failedCaptor.getValue().errorMessage()).contains("Simulated");
        assertThat(failedCaptor.getValue().transactionId()).isEqualTo(2L);

        verify(sagaEventPublisher, never()).publish(
                eq(SagaRabbitMQConfig.REPORT_COMPLETED_ROUTING_KEY), any());

        // Audit trail records PENDING creation and the FAILED transition; never GENERATED.
        verify(auditTrail).logSnapshotEvent(
                eq(77L), eq(10L), any(), eq("SNAPSHOT_PENDING"), any(), eq(2L));
        verify(auditTrail).logSnapshotEvent(
                eq(77L), eq(10L), any(), eq("SNAPSHOT_FAILED"), any(), eq(2L));
        verify(auditTrail, never()).logSnapshotEvent(
                any(), any(), any(), eq("SNAPSHOT_GENERATED"), any(), any());
    }

    @Test
    void onTransactionCompleted_scenarioD_duplicateIsNoOp() {
        TransactionCompletedEvent event = new TransactionCompletedEvent(
                3L, 10L, 100L, "FOOD", "EXPENSE", 500.0, LocalDateTime.now());
        when(processedEventRepository.existsByRoutingKeyAndEventId(
                SagaRabbitMQConfig.TRANSACTION_COMPLETED_ROUTING_KEY, "3"))
                .thenReturn(true);

        listener(false).onTransactionCompleted(event);

        verify(savedReportRepository, never()).save(any());
        verifyNoInteractions(userServiceClient, sagaEventPublisher);
        verify(processedEventRepository, never()).saveAndFlush(any());
    }

    @Test
    void onTransactionVoided_archivesGeneratedSnapshotAndPublishesReverted() {
        TransactionVoidedEvent event = new TransactionVoidedEvent(
                4L, 10L, 100L, 200L, "FOOD", "EXPENSE", 500.0, "APPROVED", "user_request");
        SavedReport snapshot = new SavedReport();
        snapshot.setId(42L);
        snapshot.setUserId(10L);
        snapshot.setStatus(ReportStatus.GENERATED);

        when(savedReportRepository.findByTransactionId(4L)).thenReturn(Optional.of(snapshot));
        when(savedReportRepository.atomicTransitionStatus(
                42L, ReportStatus.GENERATED, ReportStatus.ARCHIVED)).thenReturn(1);

        listener(false).onTransactionVoided(event);

        ArgumentCaptor<ReportRevertedEvent> revertedCaptor =
                ArgumentCaptor.forClass(ReportRevertedEvent.class);
        verify(sagaEventPublisher).publish(
                eq(SagaRabbitMQConfig.REPORT_REVERTED_ROUTING_KEY), revertedCaptor.capture());
        assertThat(revertedCaptor.getValue().reportId()).isEqualTo(42L);
        assertThat(revertedCaptor.getValue().transactionId()).isEqualTo(4L);
        verify(processedEventRepository).saveAndFlush(any(ProcessedEvent.class));

        verify(auditTrail).logSnapshotEvent(
                eq(42L), eq(10L), any(), eq("SNAPSHOT_ARCHIVED"), any(), eq(4L));
    }

    @Test
    void onTransactionVoided_preSagaVoidIsNoOp() {
        TransactionVoidedEvent event = new TransactionVoidedEvent(
                5L, 10L, 100L, null, "FOOD", "EXPENSE", 500.0, "PENDING", "duplicate");
        when(savedReportRepository.findByTransactionId(5L)).thenReturn(Optional.empty());

        listener(false).onTransactionVoided(event);

        verify(savedReportRepository, never()).atomicTransitionStatus(any(), any(), any());
        verify(sagaEventPublisher, never()).publish(any(), any());
    }

    @Test
    void onTransactionVoided_dropsPayloadMissingTransactionId() {
        TransactionVoidedEvent event = new TransactionVoidedEvent(
                null, 10L, 100L, null, "FOOD", "EXPENSE", 500.0, "APPROVED", "x");

        listener(false).onTransactionVoided(event);

        verifyNoInteractions(savedReportRepository, sagaEventPublisher);
        verify(processedEventRepository, never()).saveAndFlush(any());
    }
}
