package com.team33.financetracker.reporting.audit;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ReportAuditService {

    private final ReportAuditRepository reportAuditRepository;

    public ReportAuditService(ReportAuditRepository reportAuditRepository) {
        this.reportAuditRepository = reportAuditRepository;
    }

    public void logEvent(Long reportId, Long userId, String reportType, String action, String message) {
        try {
            ReportAuditEvent event = new ReportAuditEvent();

            event.setReportId(reportId);
            event.setUserId(userId);
            event.setReportType(reportType);
            event.setAction(action);
            event.setMessage(message);
            event.setTimestamp(LocalDateTime.now());

            reportAuditRepository.save(event);
        } catch (Exception e) {
            System.out.println("Failed to save report audit event: " + e.getMessage());
        }
    }

    public void logEventWithMetadata(Long reportId,
                                     Long userId,
                                     String reportType,
                                     String action,
                                     String message,
                                     Map<String, Object> metadata) {
        try {
            ReportAuditEvent event = new ReportAuditEvent();

            event.setReportId(reportId);
            event.setUserId(userId);
            event.setReportType(reportType);
            event.setAction(action);
            event.setMessage(message);
            event.setTimestamp(LocalDateTime.now());

            reportAuditRepository.save(event);
        } catch (Exception e) {
            System.out.println("Failed to save report audit event: " + e.getMessage());
        }
    }

    public List<ReportAuditEvent> getAllEvents() {
        return reportAuditRepository.findAll();
    }

    public List<ReportAuditEvent> getEventsByUserId(Long userId) {
        return reportAuditRepository.findByUserIdOrderByTimestampDesc(userId);
    }

    public List<ReportAuditEvent> getEventsByReportId(Long reportId) {
        return reportAuditRepository.findByReportIdOrderByTimestampDesc(reportId);
    }

    public List<ReportAuditEvent> getEventsByAction(String action) {
        return reportAuditRepository.findByActionOrderByTimestampDesc(action);
    }
}