package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;

import java.time.LocalDate;

public interface FinancialHealthScoreService {

    FinancialHealthScoreDTO getFinancialHealthScore(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );
}