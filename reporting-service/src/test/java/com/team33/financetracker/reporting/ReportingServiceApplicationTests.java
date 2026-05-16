package com.team33.financetracker.reporting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ReportingServiceApplicationTests {

    @Test
    void mainMethodExists() {
        assertDoesNotThrow(() -> {
            Class<?> appClass = ReportingServiceApplication.class;
            appClass.getDeclaredMethod("main", String[].class);
        });
    }
}