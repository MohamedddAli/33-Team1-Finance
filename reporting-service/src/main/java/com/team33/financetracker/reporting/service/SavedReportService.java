<<<<<<< HEAD
package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SavedReportService {

    List<SavedReport> getAllReports();

    Optional<SavedReport> getReportById(Long id);

    SavedReport createReport(SavedReport savedReport);

    SavedReport updateReport(Long id, SavedReport updatedReport);

    void deleteReport(Long id);

    List<SavedReport> getReportsByType(ReportType reportType);

    List<SavedReport> getReportsByStatus(ReportStatus status);

    List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    );

    SavedReport generateReportForPeriod(GenerateReportRequest request);

    SavedReport regenerateFailedReport(Long id);

    SavedReport findReportOrThrow(Long id);

    ReportDetailsDto getReportDetails(Long id);

    UserReportSummaryDTO getUserReportSummary(Long userId);

    ReportAnalyticsDTO getReportAnalytics();
=======
package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.dto.GenerateReportRequest;
import com.team33.financetracker.reporting.dto.ReportAnalyticsDTO;
import com.team33.financetracker.reporting.dto.ReportDetailsDto;
import com.team33.financetracker.reporting.dto.UserReportSummaryDTO;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.ReportType;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.dto.RegenerateReportResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SavedReportService {

    List<SavedReport> getAllReports();

    Optional<SavedReport> getReportById(Long id);

    SavedReport createReport(SavedReport savedReport);

    SavedReport updateReport(Long id, SavedReport updatedReport);

    void deleteReport(Long id);

    List<SavedReport> getReportsByType(ReportType reportType);

    List<SavedReport> getReportsByStatus(ReportStatus status);

    List<SavedReport> getReportsByTypeAndDateRange(
            ReportType reportType,
            LocalDate startDate,
            LocalDate endDate
    );

    SavedReport generateReportForPeriod(GenerateReportRequest request);

    SavedReport regenerateFailedReport(Long id);

    SavedReport findReportOrThrow(Long id);

    ReportDetailsDto getReportDetails(Long id);

    UserReportSummaryDTO getUserReportSummary(Long userId);

    ReportAnalyticsDTO getReportAnalytics();
    RegenerateReportResult regenerateReportWithSnapshot(Long id, RegenerateReportRequest request);
>>>>>>> 6db7e12 (feat(reporting): S5-F10 financial health score service (43-14182))
}