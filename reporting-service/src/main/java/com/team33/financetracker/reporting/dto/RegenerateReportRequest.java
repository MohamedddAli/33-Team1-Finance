package com.team33.financetracker.reporting.dto;

import java.util.HashMap;
import java.util.Map;

public class RegenerateReportRequest {

    private Boolean archivePrevious;
    private String reason;
    private Map<String, Object> metadata = new HashMap<>();

    public RegenerateReportRequest() {
    }

    public Boolean getArchivePrevious() {
        return archivePrevious;
    }

    public void setArchivePrevious(Boolean archivePrevious) {
        this.archivePrevious = archivePrevious;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }
}