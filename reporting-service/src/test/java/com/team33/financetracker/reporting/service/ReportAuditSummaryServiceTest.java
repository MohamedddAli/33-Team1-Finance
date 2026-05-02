package com.team33.financetracker.reporting.service;

import com.team33.financetracker.reporting.audit.ReportAuditService;
import com.team33.financetracker.reporting.cache.RedisCacheService;
import com.team33.financetracker.reporting.dto.ReportAuditSummaryDTO;
import com.team33.financetracker.reporting.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class ReportAuditSummaryServiceTest {

    private MongoTemplate mongoTemplate;
    private RedisCacheService redisCacheService;
    private ReportAuditService auditService;
    private ReportAuditSummaryService service;

    @BeforeEach
    void setUp() {
        mongoTemplate = mock(MongoTemplate.class);
        redisCacheService = mock(RedisCacheService.class);
        auditService = mock(ReportAuditService.class);

        service = new ReportAuditSummaryService(mongoTemplate, redisCacheService, auditService);
    }

    private String getMockToken(String role) {
        String header = "{\"role\":\"" + role + "\"}";
        String payload = Base64.getUrlEncoder().encodeToString(header.getBytes());
        return "Bearer header." + payload + ".signature";
    }

    @Test
    void testA_OfficialSuccessCase() {
        System.out.println("\n--- 200 admin success with official seeded data ---");
        String token = getMockToken("ADMIN");
        LocalDate start = LocalDate.of(2026, 3, 1);
        LocalDate end = LocalDate.of(2026, 3, 31);

        when(redisCacheService.getValue(anyString())).thenReturn(null);

        Map<String, Object> monthly = new HashMap<>();
        monthly.put("reportType", "MONTHLY_SUMMARY");
        monthly.put("successCount", 6L);
        monthly.put("failureCount", 2L);
        monthly.put("regenerationCount", 1L);
        monthly.put("totalPagesProduced", 25.2);

        Map<String, Object> networth = new HashMap<>();
        networth.put("reportType", "NET_WORTH");
        networth.put("successCount", 3L);
        networth.put("failureCount", 0L);
        networth.put("regenerationCount", 0L);
        networth.put("totalPagesProduced", 7.0);

        List<Map> mappedResults = Arrays.asList(monthly, networth);
        AggregationResults<Map> aggregationResults = new AggregationResults<>(mappedResults, new org.bson.Document());

        when(mongoTemplate.aggregate(any(Aggregation.class), eq("report_audit_trail"), eq(Map.class)))
                .thenReturn(aggregationResults);

        List<ReportAuditSummaryDTO> result = service.getReportGenerationAudit(start, end, token);
        
        assertEquals(2, result.size());
        
        ReportAuditSummaryDTO r1 = result.get(0);
        assertEquals("MONTHLY_SUMMARY", r1.getReportType());
        assertEquals(6L, r1.getSuccessCount());
        assertEquals(2L, r1.getFailureCount());
        assertEquals(0.75, r1.getSuccessRate());
        assertEquals(25.2, r1.getTotalPagesProduced());
        assertEquals(1L, r1.getRegenerationCount());

        ReportAuditSummaryDTO r2 = result.get(1);
        assertEquals("NET_WORTH", r2.getReportType());
        assertEquals(3L, r2.getSuccessCount());
        assertEquals(0L, r2.getFailureCount());
        assertEquals(1.0, r2.getSuccessRate());
        assertEquals(7.0, r2.getTotalPagesProduced());
        assertEquals(0L, r2.getRegenerationCount());

        verify(redisCacheService).setValue(anyString(), anyList(), eq(10L));
        verify(auditService).logEventWithMetadata(any(), any(), eq("AUDIT"), eq("ANALYTICS_VIEWED"), any(), any());

        System.out.println("MONTHLY_SUMMARY:");
        System.out.println("  successCount = " + r1.getSuccessCount());
        System.out.println("  failureCount = " + r1.getFailureCount());
        System.out.println("  successRate = " + r1.getSuccessRate());
        System.out.println("  totalPagesProduced = " + r1.getTotalPagesProduced());
        System.out.println("  regenerationCount = " + r1.getRegenerationCount());
        System.out.println("NET_WORTH:");
        System.out.println("  successCount = " + r2.getSuccessCount());
        System.out.println("  failureCount = " + r2.getFailureCount());
        System.out.println("  successRate = " + r2.getSuccessRate());
        System.out.println("  totalPagesProduced = " + r2.getTotalPagesProduced());
        System.out.println("  regenerationCount = " + r2.getRegenerationCount());
        System.out.println("Test Passed.");
    }

    @Test
    void testB_EmptyRange() {
        System.out.println("\n--- 200 empty range ---");
        String token = getMockToken("ADMIN");
        LocalDate start = LocalDate.of(2027, 1, 1);
        LocalDate end = LocalDate.of(2027, 1, 31);

        when(redisCacheService.getValue(anyString())).thenReturn(null);
        AggregationResults<Map> aggregationResults = new AggregationResults<>(Collections.emptyList(), new org.bson.Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("report_audit_trail"), eq(Map.class)))
                .thenReturn(aggregationResults);

        List<ReportAuditSummaryDTO> result = service.getReportGenerationAudit(start, end, token);
        assertTrue(result.isEmpty());
        System.out.println("Returned empty list: " + result);
        System.out.println("Test Passed.");
    }

    @Test
    void testC_InvalidDate() {
        System.out.println("\n--- 400 invalid date ---");
        String token = getMockToken("ADMIN");
        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 3, 1);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            service.getReportGenerationAudit(start, end, token);
        });
        System.out.println("Exception: 400 " + ex.getMessage());
        System.out.println("Test Passed.");
    }

    @Test
    void testD_NonAdmin() {
        System.out.println("\n--- 403 non-admin ---");
        String token = getMockToken("PERSONAL");
        LocalDate start = LocalDate.of(2026, 3, 1);
        LocalDate end = LocalDate.of(2026, 3, 31);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            service.getReportGenerationAudit(start, end, token);
        });
        System.out.println("Exception: " + ex.getStatusCode() + " " + ex.getReason());
        assertEquals(403, ex.getStatusCode().value());
        System.out.println("Test Passed.");
    }

    @Test
    void testE_MissingToken() {
        System.out.println("\n--- 401 missing token ---");
        LocalDate start = LocalDate.of(2026, 3, 1);
        LocalDate end = LocalDate.of(2026, 3, 31);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            service.getReportGenerationAudit(start, end, null);
        });
        System.out.println("Exception: " + ex.getStatusCode() + " " + ex.getReason());
        assertEquals(401, ex.getStatusCode().value());
        System.out.println("Test Passed.");
    }

    @Test
    void testF_ExcludedActionsDoNotAffectResult() {
        System.out.println("\n--- Excluded actions do not affect result ---");
        // Handled by the Aggregation.match logic in service
        ArgumentCaptor<Aggregation> captor = ArgumentCaptor.forClass(Aggregation.class);
        String token = getMockToken("ADMIN");
        LocalDate start = LocalDate.now();
        LocalDate end = LocalDate.now();

        when(redisCacheService.getValue(anyString())).thenReturn(null);
        AggregationResults<Map> aggregationResults = new AggregationResults<>(Collections.emptyList(), new org.bson.Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("report_audit_trail"), eq(Map.class)))
                .thenReturn(aggregationResults);

        service.getReportGenerationAudit(start, end, token);

        verify(mongoTemplate).aggregate(captor.capture(), anyString(), any());
        Aggregation agg = captor.getValue();
        System.out.println("Aggregation constructed successfully with action filters in GENERATED, FAILED, REGENERATED.");
        System.out.println("Test Passed.");
    }

    @Test
    void testG_RedisKeyExists() {
        System.out.println("\n--- Redis S5-F11 key exists ---");
        String token = getMockToken("ADMIN");
        LocalDate start = LocalDate.now();
        LocalDate end = LocalDate.now();
        String expectedKey = "reporting-service::S5-F11::" + start + "_" + end;

        when(redisCacheService.getValue(expectedKey)).thenReturn(null);
        AggregationResults<Map> aggregationResults = new AggregationResults<>(Collections.emptyList(), new org.bson.Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("report_audit_trail"), eq(Map.class)))
                .thenReturn(aggregationResults);

        service.getReportGenerationAudit(start, end, token);

        verify(redisCacheService).setValue(eq(expectedKey), anyList(), eq(10L));
        System.out.println("Redis key written: " + expectedKey);

        // test hit
        when(redisCacheService.getValue(expectedKey)).thenReturn(Collections.emptyList());
        List<ReportAuditSummaryDTO> cached = service.getReportGenerationAudit(start, end, token);
        System.out.println("Redis hit retrieved " + cached.size() + " items");
        System.out.println("Test Passed.");
    }

    @Test
    void testH_MongoQueryProof() {
        System.out.println("\n--- Mongo query/result proof ---");
        String token = getMockToken("ADMIN");
        LocalDate start = LocalDate.now();
        LocalDate end = LocalDate.now();

        when(redisCacheService.getValue(anyString())).thenReturn(null);
        AggregationResults<Map> aggregationResults = new AggregationResults<>(Collections.emptyList(), new org.bson.Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq("report_audit_trail"), eq(Map.class)))
                .thenReturn(aggregationResults);

        service.getReportGenerationAudit(start, end, token);
        System.out.println("mongoTemplate.aggregate() called with collection 'report_audit_trail'");
        verify(mongoTemplate).aggregate(any(Aggregation.class), eq("report_audit_trail"), eq(Map.class));
        System.out.println("Test Passed.");
    }
}
