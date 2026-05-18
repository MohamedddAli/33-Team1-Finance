package com.team33.financetracker.reporting.controller;

import com.team33.financetracker.reporting.dto.FinancialHealthScoreDTO;
import com.team33.financetracker.reporting.dto.ReportAuditSummaryDTO;
import com.team33.financetracker.reporting.service.ReportAuditSummaryService;
import com.team33.financetracker.reporting.service.ReportingAnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AnalyticsControllerTest {

    @Mock
    private ReportingAnalyticsService analyticsService;

    @Mock
    private ReportAuditSummaryService auditSummaryService;

    @InjectMocks
    private AnalyticsController analyticsController;

    private FinancialHealthScoreDTO dummyScore;
    private List<ReportAuditSummaryDTO> dummyAuditSummary;

    @BeforeEach
    void setUp() {
        dummyScore = FinancialHealthScoreDTO.builder()
                .compositeScore(85.0)
                .build();

        ReportAuditSummaryDTO auditDto = ReportAuditSummaryDTO.builder()
                .reportType("MONTHLY_SUMMARY")
                .successCount(10L)
                .build();
        dummyAuditSummary = Collections.singletonList(auditDto);
    }

    @Test
    void getFinancialHealthScore_ValidDates_ReturnsOk() {
        LocalDate startDate = LocalDate.of(2026, 3, 1);
        LocalDate endDate = LocalDate.of(2026, 4, 1);
        Long userId = 1L;
        String authHeader = "Bearer TOKEN";

        when(analyticsService.getFinancialHealthScore(eq(userId), eq(startDate), eq(endDate), eq(authHeader)))
                .thenReturn(dummyScore);

        ResponseEntity<FinancialHealthScoreDTO> response = analyticsController.getFinancialHealthScore(userId, startDate, endDate, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(85.0, response.getBody().getCompositeScore());
    }

    @Test
    void getFinancialHealthScore_StartDateAfterEndDate_ThrowsBadRequest() {
        LocalDate startDate = LocalDate.of(2026, 4, 1);
        LocalDate endDate = LocalDate.of(2026, 3, 1);
        Long userId = 1L;
        String authHeader = "Bearer TOKEN";

        com.team33.financetracker.reporting.exception.BadRequestException exception = assertThrows(
                com.team33.financetracker.reporting.exception.BadRequestException.class,
                () -> analyticsController.getFinancialHealthScore(userId, startDate, endDate, authHeader)
        );

        assertEquals("Start date cannot be after end date", exception.getMessage());
    }

    @Test
    void getReportGenerationAudit_ReturnsOk() {
        LocalDate startDate = LocalDate.of(2026, 3, 1);
        LocalDate endDate = LocalDate.of(2026, 4, 1);
        String authHeader = "Bearer TOKEN";

        when(auditSummaryService.getReportGenerationAudit(eq(startDate), eq(endDate), eq(authHeader)))
                .thenReturn(dummyAuditSummary);

        ResponseEntity<java.util.List<com.team33.financetracker.reporting.dto.ReportAuditSummaryDTO>> response = 
                analyticsController.getReportGenerationAudit(startDate, endDate, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("MONTHLY_SUMMARY", response.getBody().get(0).getReportType());
    }
}
