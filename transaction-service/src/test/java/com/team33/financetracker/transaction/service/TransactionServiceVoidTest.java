package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.client.AccountServiceClient;
import com.team33.financetracker.transaction.client.BudgetServiceClient;
import com.team33.financetracker.transaction.client.UserServiceClient;
import com.team33.financetracker.transaction.config.RabbitMQConfig;
import com.team33.financetracker.transaction.events.TransactionVoidedEvent;
import com.team33.financetracker.transaction.messaging.RabbitMQEventPublisher;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionCategory;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.observer.TransactionObserver;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit coverage for S3-F7 void + compensation trigger (spec §8.4, §8.6 Scenario C).
 * Asserts: previousStatus is captured BEFORE the mutation, every voidable
 * state per the §8.4 diagram is accepted, terminal states are rejected,
 * the published event carries the spec payload, and no direct
 * account-balance reversal happens locally (S2 owns it now).
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceVoidTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private UserServiceClient userServiceClient;
    @Mock private AccountServiceClient accountServiceClient;
    @Mock private BudgetServiceClient budgetServiceClient;
    @Mock private RabbitMQEventPublisher rabbitMQEventPublisher;

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(
                transactionRepository,
                List.<TransactionObserver>of(),
                userServiceClient,
                accountServiceClient,
                budgetServiceClient,
                rabbitMQEventPublisher);
    }

    /** Spec §8.6 Scenario C — direct void on APPROVED → previousStatus=APPROVED on event. */
    @Test
    void voidTransaction_scenarioC_directVoidFromApproved() {
        Transaction approved = sample(TransactionStatus.APPROVED);
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(approved));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Transaction result = service.voidTransaction(1L, "user_request");

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.VOIDED);
        assertThat(result.getPreviousStatus()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(result.getReason()).isEqualTo("user_request");

        ArgumentCaptor<TransactionVoidedEvent> captor =
                ArgumentCaptor.forClass(TransactionVoidedEvent.class);
        verify(rabbitMQEventPublisher).publish(
                eq(RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE),
                eq("transaction.voided"),
                captor.capture());
        TransactionVoidedEvent event = captor.getValue();
        assertThat(event.transactionId()).isEqualTo(1L);
        assertThat(event.userId()).isEqualTo(10L);
        assertThat(event.accountId()).isEqualTo(100L);
        assertThat(event.toAccountId()).isEqualTo(200L);
        assertThat(event.category()).isEqualTo("FOOD");
        assertThat(event.type()).isEqualTo("EXPENSE");
        assertThat(event.amount()).isEqualTo(500.0);
        assertThat(event.previousStatus()).isEqualTo("APPROVED");
        assertThat(event.reason()).isEqualTo("user_request");

        verifyNoInteractions(userServiceClient, accountServiceClient, budgetServiceClient);
    }

    @Test
    void voidTransaction_fromPendingCarriesPreviousStatusPending() {
        Transaction pending = sample(TransactionStatus.PENDING);
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Transaction result = service.voidTransaction(1L, "duplicate");

        assertThat(result.getPreviousStatus()).isEqualTo(TransactionStatus.PENDING);

        ArgumentCaptor<TransactionVoidedEvent> captor =
                ArgumentCaptor.forClass(TransactionVoidedEvent.class);
        verify(rabbitMQEventPublisher).publish(any(), any(), captor.capture());
        assertThat(captor.getValue().previousStatus()).isEqualTo("PENDING");
    }

    /**
     * Mid-saga void: spec §8.4 calls out COMPLETING / REPORT_PENDING / REPORT_FAILED
     * as valid voidable states. REPORTED is also voidable as a post-completion
     * refund / chargeback path — S1/S4/S5 compensation handlers already accept
     * REPORTED as a previousStatus for rollback per spec §8.7, so allowing the
     * void here lets the same handlers fire for a fully-completed transaction.
     * Each must surface its own previousStatus so the downstream consumers know
     * whether to reverse a prior balance/budget mutation.
     */
    @Test
    void voidTransaction_acceptsAllMidSagaStates() {
        Stream.of(TransactionStatus.COMPLETING,
                  TransactionStatus.REPORT_PENDING,
                  TransactionStatus.REPORT_FAILED,
                  TransactionStatus.REPORTED).forEach(state -> {
            Transaction txn = sample(state);
            when(transactionRepository.findById(1L)).thenReturn(Optional.of(txn));
            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Transaction result = service.voidTransaction(1L, "manual_cancel");

            assertThat(result.getPreviousStatus()).isEqualTo(state);
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.VOIDED);
        });
    }

    @Test
    void voidTransaction_rejectsTerminalStates() {
        // REPORTED is intentionally excluded — it's voidable as a chargeback
        // entry point (see voidTransaction_acceptsAllMidSagaStates).
        Stream.of(TransactionStatus.COMPLETED,
                  TransactionStatus.VOIDED,
                  TransactionStatus.REVERTED).forEach(state -> {
            Transaction txn = sample(state);
            when(transactionRepository.findById(1L)).thenReturn(Optional.of(txn));

            assertThatThrownBy(() -> service.voidTransaction(1L, "late"))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("cannot be voided");
        });
        verify(transactionRepository, never()).save(any());
        verifyNoInteractions(rabbitMQEventPublisher);
    }

    @Test
    void voidTransaction_throws404WhenMissing() {
        when(transactionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.voidTransaction(99L, "user_request"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Transaction not found");

        verify(transactionRepository, never()).save(any());
        verifyNoInteractions(rabbitMQEventPublisher);
    }

    private static Transaction sample(TransactionStatus status) {
        Transaction t = new Transaction();
        t.setId(1L);
        t.setUserId(10L);
        t.setAccountId(100L);
        t.setToAccountId(200L);
        t.setAmount(500.0);
        t.setCurrency("USD");
        t.setType(TransactionType.EXPENSE);
        t.setCategory(TransactionCategory.FOOD);
        t.setStatus(status);
        return t;
    }
}
