package com.team33.financetracker.reporting.snapshot;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReportSnapshotRepository extends MongoRepository<ReportSnapshot, String> {

    List<ReportSnapshot> findByReportIdOrderBySnapshotCreatedAtDesc(Long reportId);
}