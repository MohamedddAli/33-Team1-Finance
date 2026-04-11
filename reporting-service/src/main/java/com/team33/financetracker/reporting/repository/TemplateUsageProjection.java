package com.team33.financetracker.reporting.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TemplateUsageProjection {
    Long getTemplateId();
    String getCode();
    String getTemplateType();
    Integer getMaxPages();
    Integer getTimesUsed();
    BigDecimal getTotalPagesGenerated();
    Boolean getActive();
    LocalDate getExpiryDate();
}