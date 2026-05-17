package com.team33.financetracker.user.dto;

import java.time.LocalDateTime;
import java.util.Map;

public class ActivityEventDTO {

    private String action;
    private LocalDateTime timestamp;
    private Map<String, Object> details;

    public ActivityEventDTO() {}

    public ActivityEventDTO(String action, LocalDateTime timestamp, Map<String, Object> details) {
        this.action = action;
        this.timestamp = timestamp;
        this.details = details;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Map<String, Object> getDetails() {
        return details;
    }

    public void setDetails(Map<String, Object> details) {
        this.details = details;
    }
}
