package com.team33.financetracker.reporting.service.impl;

import com.team33.financetracker.reporting.dto.ArchiveReportRequest;
import com.team33.financetracker.reporting.exception.BadRequestException;
import com.team33.financetracker.reporting.exception.ResourceNotFoundException;
import com.team33.financetracker.reporting.model.ReportStatus;
import com.team33.financetracker.reporting.model.SavedReport;
import com.team33.financetracker.reporting.repository.SavedReportRepository;
import com.team33.financetracker.reporting.service.SavedReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class SavedReportServiceImpl implements SavedReportService {

    private final SavedReportRepository savedReportRepository;

    public SavedReportServiceImpl(SavedReportRepository savedReportRepository) {
        this.savedReportRepository = savedReportRepository;
    }

    @Override
    @Transactional
    public SavedReport archiveReport(Long id, ArchiveReportRequest request) {
        SavedReport report = savedReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found with id: " + id));

        if (report.getStatus() != ReportStatus.GENERATED) {
            throw new BadRequestException("Only GENERATED reports can be archived");
        }

        report.setStatus(ReportStatus.ARCHIVED);

        Map<String, Object> config = report.getReportConfig();
        if (config == null) {
            config = new HashMap<>();
        }

        config.put("archiveReason", request.getReason());
        config.put("archivedAt", LocalDateTime.now().toString());

        report.setReportConfig(config);

        return savedReportRepository.save(report);
    }
}