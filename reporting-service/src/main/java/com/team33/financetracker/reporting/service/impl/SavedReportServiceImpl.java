package com.team33.financetracker.reporting.service.impl;

import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SavedReportServiceImpl implements SavedReportService {

    private final SavedReportRepository savedReportRepository;

    public SavedReportServiceImpl(SavedReportRepository savedReportRepository) {
        this.savedReportRepository = savedReportRepository;
    }

    @Override
    public UserReportSummaryDTO getUserReportSummary(Long userId) {
        long userExists = savedReportRepository.countUserById(userId);
        if (userExists == 0) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }

        long totalReports = savedReportRepository.countAllReportsByUserId(userId);
        List<Object[]> rows = savedReportRepository.getGeneratedReportCountsGroupedByType(userId);

        Map<String, Integer> typeBreakdown = new HashMap<>();
        long generatedCount = 0;

        for (Object[] row : rows) {
            String reportType = String.valueOf(row[0]);
            int count = ((Number) row[1]).intValue();

            typeBreakdown.put(reportType, count);
            generatedCount += count;
        }

        return new UserReportSummaryDTO(
                userId,
                totalReports,
                generatedCount,
                typeBreakdown
        );
    }
}