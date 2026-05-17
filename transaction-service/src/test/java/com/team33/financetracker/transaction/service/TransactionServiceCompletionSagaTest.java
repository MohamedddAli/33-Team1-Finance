package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.client.AccountServiceClient;
import com.team33.financetracker.transaction.client.BudgetServiceClient;
import com.team33.financetracker.transaction.client.UserServiceClient;
import com.team33.financetracker.transaction.config.RabbitMQConfig;
import com.team33.financetracker.transaction.dto.AccountDTO;
import com.team33.financetracker.transaction.dto.BudgetDTO;
import com.team33.financetracker.transaction.dto.UserDTO;
import com.team33.financetracker.transaction.events.TransactionCompletedEvent;
import com.team33.financetracker.transaction.messaging.RabbitMQEventPublisher;
import com.team33.financetracker.transaction.model.Transaction;
import com.team33.financetracker.transaction.model.TransactionCategory;
import com.team33.financetracker.transaction.model.TransactionStatus;
import com.team33.financetracker.transaction.model.TransactionType;
import com.team33.financetracker.transaction.observer.TransactionObserver;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit coverage for S3-F4 saga trigger (spec §8.3, §8.6 Scenario A).
 * Asserts: the three Feign pre-checks gate completion, the happy path
 * sets COMPLETING and publishes transaction.completed with the spec payload,
 * and a missing ACTIVE budget (404) is tolerated.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceCompletionSagaTest {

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

    @Test
    void completeTransaction_happyPath_setsCompletingAndPublishesEvent() {
        Transaction approved = approvedTransaction();
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(approved));
        when(userServiceClient.getUser(10L))
                .thenReturn(new UserDTO(10L, "alice", "alice@x", "USER", "ACTIVE"));
        when(accountServiceClient.getAccount(100L))
                .thenReturn(new AccountDTO(100L, "ACTIVE"));
        when(budgetServiceClient.getActiveBudget(10L, "FOOD"))
                .thenReturn(new BudgetDTO(7L, 10L, "FOOD", "ACTIVE"));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Transaction result = service.completeTransaction(1L);

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.COMPLETING);

        ArgumentCaptor<TransactionCompletedEvent> captor =
                ArgumentCaptor.forClass(TransactionCompletedEvent.class);
        verify(rabbitMQEventPublisher).publish(
                eq(RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE),
                eq("transaction.completed"),
                captor.capture());
        TransactionCompletedEvent event = captor.getValue();
        assertThat(event.transactionId()).isEqualTo(1L);
        assertThat(event.userId()).isEqualTo(10L);
        assertThat(event.accountId()).isEqualTo(100L);
        assertThat(event.category()).isEqualTo("FOOD");
        assertThat(event.type()).isEqualTo("EXPENSE");
        assertThat(event.amount()).isEqualTo(500.0);
        assertThat(event.completedAt()).isNotNull();
    }

    @Test
    void completeTransaction_rejectsWhenUserNotActive() {
        Transaction approved = approvedTransaction();
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(approved));
        when(userServiceClient.getUser(10L))
                .thenReturn(new UserDTO(10L, "alice", "alice@x", "USER", "DEACTIVATED"));

        assertThatThrownBy(() -> service.completeTransaction(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("User is not active");

        verify(transactionRepository, never()).save(any());
        verifyNoInteractions(rabbitMQEventPublisher);
    }

    @Test
    void completeTransaction_rejectsWhenAccountNotActive() {
        Transaction approved = approvedTransaction();
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(approved));
        when(userServiceClient.getUser(10L))
                .thenReturn(new UserDTO(10L, "alice", "alice@x", "USER", "ACTIVE"));
        when(accountServiceClient.getAccount(100L))
                .thenReturn(new AccountDTO(100L, "FROZEN"));

        assertThatThrownBy(() -> service.completeTransaction(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Account is not active");

        verify(transactionRepository, never()).save(any());
        verifyNoInteractions(rabbitMQEventPublisher);
    }

    @Test
    void completeTransaction_missingBudgetIsTolerated() {
        Transaction approved = approvedTransaction();
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(approved));
        when(userServiceClient.getUser(10L))
                .thenReturn(new UserDTO(10L, "alice", "alice@x", "USER", "ACTIVE"));
        when(accountServiceClient.getAccount(100L))
                .thenReturn(new AccountDTO(100L, "ACTIVE"));
        when(budgetServiceClient.getActiveBudget(10L, "FOOD"))
                .thenThrow(notFoundFeign("/api/budgets/user/10/active"));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Transaction result = service.completeTransaction(1L);

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.COMPLETING);
        verify(rabbitMQEventPublisher).publish(
                eq(RabbitMQConfig.TRANSACTION_EVENTS_EXCHANGE),
                eq("transaction.completed"),
                any(TransactionCompletedEvent.class));
    }

    @Test
    void completeTransaction_rejectsWhenNotApproved() {
        Transaction pending = approvedTransaction();
        pending.setStatus(TransactionStatus.PENDING);
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.completeTransaction(1L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("APPROVED");

        verifyNoInteractions(userServiceClient, accountServiceClient,
                budgetServiceClient, rabbitMQEventPublisher);
    }

    private static Transaction approvedTransaction() {
        Transaction t = new Transaction();
        t.setId(1L);
        t.setUserId(10L);
        t.setAccountId(100L);
        t.setAmount(500.0);
        t.setCurrency("USD");
        t.setType(TransactionType.EXPENSE);
        t.setCategory(TransactionCategory.FOOD);
        t.setStatus(TransactionStatus.APPROVED);
        return t;
    }

    private static FeignException.NotFound notFoundFeign(String url) {
        Request request = Request.create(
                Request.HttpMethod.GET, url, java.util.Map.of(),
                null, StandardCharsets.UTF_8, new RequestTemplate());
        return new FeignException.NotFound("not found", request, null, java.util.Map.of());
    }
}
