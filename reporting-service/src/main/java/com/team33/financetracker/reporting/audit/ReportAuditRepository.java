package com.team33.financetracker.reporting.audit;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReportAuditRepository extends MongoRepository<ReportAuditEvent, String> {

    List<ReportAuditEvent> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ReportAuditEvent> findByReportIdOrderByCreatedAtDesc(Long reportId);

    List<ReportAuditEvent> findByActionOrderByCreatedAtDesc(String action);
}