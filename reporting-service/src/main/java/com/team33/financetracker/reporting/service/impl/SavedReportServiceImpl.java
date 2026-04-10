package com.team33.financetracker.reporting.service.impl;

import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class SavedReportServiceImpl implements SavedReportService {

    private final SavedReportRepository savedReportRepository;

    public SavedReportServiceImpl(SavedReportRepository savedReportRepository) {
        this.savedReportRepository = savedReportRepository;
    }

    @Override
    public ReportAnalyticsDTO getReportAnalytics(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate cannot be after endDate");
        }

        Object[] row = savedReportRepository.getReportAnalyticsByDateRange(startDate, endDate);

        Long totalGenerated = row[0] == null ? 0L : ((Number) row[0]).longValue();
        Long totalReports = row[1] == null ? 0L : ((Number) row[1]).longValue();
        Double averagePeriodDays = row[2] == null ? 0.0 : ((Number) row[2]).doubleValue();
        Long archivedCount = row[3] == null ? 0L : ((Number) row[3]).longValue();
        Long failedCount = row[4] == null ? 0L : ((Number) row[4]).longValue();

        return new ReportAnalyticsDTO(
                totalGenerated,
                totalReports,
                averagePeriodDays,
                archivedCount,
                failedCount
        );
    }
}