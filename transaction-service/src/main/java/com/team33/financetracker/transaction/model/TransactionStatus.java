package com.team33.financetracker.transaction.model;

public enum TransactionStatus {
    PENDING,
    APPROVED,
    /**
     * COMPLETED is still set, but only after the saga reaches REPORTED
     * (i.e., the audit trail proves the transaction is fully settled).
     */
    COMPLETED,
    VOIDED,

    // Saga-related statuses
    
    /**
     * S3 sets this immediately before publishing transaction.completed
     */
    COMPLETING,
    
    /**
     * S3 sets this when report.initiated event is consumed (S5 has begun creating the snapshot)
     */
    REPORT_PENDING,
    
    /**
     * S3 sets this when report.completed event is consumed (snapshot persisted to S5's PG + audit trail)
     */
    REPORTED,
    
    /**
     * S3 sets this when report.failed event is consumed (snapshot creation failed; triggers compensation)
     */
    REPORT_FAILED,
    
    /**
     * S3 sets this when report.reverted event is consumed (compensation cascade complete)
     */
    REVERTED
}