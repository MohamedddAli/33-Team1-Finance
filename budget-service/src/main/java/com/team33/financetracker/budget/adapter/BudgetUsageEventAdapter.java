package com.team33.financetracker.budget.adapter;

import com.team33.financetracker.budget.dto.BudgetUsageDTO;
import com.team33.financetracker.budget.model.cassandra.BudgetUsageEvent;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class BudgetUsageEventAdapter {

    public BudgetUsageDTO adapt(BudgetUsageEvent event) {
        return BudgetUsageDTO.builder()
                .timestamp(formatTimestamp(event))
                .spentAmount(event.getSpentAmount())
                .remainingAmount(event.getRemainingAmount())
                .percentUsed(event.getPercentUsed())
                .category(event.getCategory())
                .notes(event.getNotes())
                .build();
    }

    private String formatTimestamp(BudgetUsageEvent event) {
        if (event.getTimestamp() == null) {
            return null;
        }
        return DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.ofInstant(event.getTimestamp(), ZoneOffset.UTC));
    }
}
