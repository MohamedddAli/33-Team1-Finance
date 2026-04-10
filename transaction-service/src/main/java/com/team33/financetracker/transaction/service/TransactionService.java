package com.team33.financetracker.transaction.service;

import com.team33.financetracker.transaction.dto.TransactionAnalyticsDTO;
import com.team33.financetracker.transaction.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public TransactionAnalyticsDTO getAnalytics(LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        Object[] row = transactionRepository.aggregateAnalytics(startDateTime, endDateTime);

        // Postgres returns a single row wrapped in an outer array when mapped to Object[]
        Object[] values = (row != null && row.length == 1 && row[0] instanceof Object[])
                ? (Object[]) row[0]
                : row;

        long totalTransactions      = toLong(values[0]);
        long completedTransactions  = toLong(values[1]);
        long voidedTransactions     = toLong(values[2]);
        BigDecimal totalIncome      = toBigDecimal(values[3]);
        BigDecimal totalExpenses    = toBigDecimal(values[4]);

        double savingsRate;
        if (totalIncome.compareTo(BigDecimal.ZERO) > 0) {
            savingsRate = totalIncome.subtract(totalExpenses)
                    .divide(totalIncome, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .doubleValue();
        } else {
            savingsRate = 0.0;
        }

        return new TransactionAnalyticsDTO(
                totalTransactions,
                completedTransactions,
                voidedTransactions,
                totalIncome,
                totalExpenses,
                savingsRate
        );
    }

    private static long toLong(Object value) {
        if (value == null) return 0L;
        if (value instanceof Number n) return n.longValue();
        return Long.parseLong(value.toString());
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(value.toString());
    }
}