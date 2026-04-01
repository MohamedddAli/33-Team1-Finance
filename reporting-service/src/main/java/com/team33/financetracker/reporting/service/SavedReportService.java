package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.model.SavedReportStatus;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class SavedReportService {

    private final SavedReportRepository savedReportRepository;

    public SavedReportService(SavedReportRepository savedReportRepository) {
        this.savedReportRepository = savedReportRepository;
    }

    public List<SavedReport> getAllReports() {
        return savedReportRepository.findAll();
    }

    public Optional<SavedReport> getReportById(Long id) {
        return savedReportRepository.findById(id);
    }

    public SavedReport createReport(SavedReport savedReport) {
        return savedReportRepository.save(savedReport);
    }

    public SavedReport updateReport(Long id, SavedReport updatedReport) {
        Optional<SavedReport> existingReport = savedReportRepository.findById(id);

        if (existingReport.isPresent()) {
            SavedReport report = existingReport.get();
            report.setUserId(updatedReport.getUserId());
            report.setName(updatedReport.getName());
            report.setReportType(updatedReport.getReportType());
            report.setPeriodStart(updatedReport.getPeriodStart());
            report.setPeriodEnd(updatedReport.getPeriodEnd());
            report.setStatus(updatedReport.getStatus());
            report.setReportConfig(updatedReport.getReportConfig());

            return savedReportRepository.save(report);
        }

        return null;
    }

    public void deleteReport(Long id) {
        savedReportRepository.deleteById(id);
    }

    public List<SavedReport> getReportsByType(ReportType reportType) {
        return savedReportRepository.findByReportType(reportType);
    }

    public List<SavedReport> getReportsByStatus(SavedReportStatus status) {
        return savedReportRepository.findByStatus(status);
    }

    public List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (reportType == null || startDate == null || endDate == null) {
            return List.of();
        }

        return savedReportRepository
                .findByReportTypeAndPeriodStartGreaterThanEqualAndPeriodEndLessThanEqual(
                        reportType,
                        startDate,
                        endDate
                );
    }
}