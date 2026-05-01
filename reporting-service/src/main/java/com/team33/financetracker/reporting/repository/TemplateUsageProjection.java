package com.team33.financetracker.reporting.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface TemplateUsageProjection {

    Long getTemplateId();

    String getCode();

    String getTemplateType();

    Double getMaxPages();

    Integer getTimesUsed();

    BigDecimal getTotalPagesGenerated();

    Boolean getActive();

    LocalDateTime getExpiryDate();
}