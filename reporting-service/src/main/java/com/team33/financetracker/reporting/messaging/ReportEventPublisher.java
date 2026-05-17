package com.team33.financetracker.reporting.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.reporting.model.SavedReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class ReportEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(ReportEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public ReportEventPublisher(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishReportGenerated(SavedReport report) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("status", report.getStatus() != null ? report.getStatus().name() : null);
        metadata.put("periodStart", report.getPeriodStart() != null ? report.getPeriodStart().toString() : null);
        metadata.put("periodEnd", report.getPeriodEnd() != null ? report.getPeriodEnd().toString() : null);

        publish(
                ReportingRabbitMQConfig.REPORT_GENERATED_ROUTING_KEY,
                new ReportEventPayload(
                        report.getId(),
                        report.getUserId(),
                        report.getReportType() != null ? report.getReportType().name() : null,
                        "REPORT_GENERATED",
                        "Report generated successfully",
                        metadata
                )
        );
    }

    public void publishReportRegenerated(SavedReport report, String strategy, boolean snapshotCreated) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("status", report.getStatus() != null ? report.getStatus().name() : null);
        metadata.put("strategy", strategy);
        metadata.put("snapshotCreated", snapshotCreated);

        publish(
                ReportingRabbitMQConfig.REPORT_REGENERATED_ROUTING_KEY,
                new ReportEventPayload(
                        report.getId(),
                        report.getUserId(),
                        report.getReportType() != null ? report.getReportType().name() : null,
                        "REPORT_REGENERATED",
                        "Report regenerated successfully",
                        metadata
                )
        );
    }

    public void publishReportRegenerationDenied(SavedReport report, String reason) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("reason", reason);
        metadata.put("status", report.getStatus() != null ? report.getStatus().name() : null);

        publish(
                ReportingRabbitMQConfig.REPORT_REGENERATION_DENIED_ROUTING_KEY,
                new ReportEventPayload(
                        report.getId(),
                        report.getUserId(),
                        report.getReportType() != null ? report.getReportType().name() : null,
                        "REPORT_REGENERATION_DENIED",
                        "Report regeneration was denied",
                        metadata
                )
        );
    }

    private void publish(String routingKey, ReportEventPayload payload) {
        try {
            String jsonPayload = objectMapper.writeValueAsString(payload);
            MDC.put("reportId", String.valueOf(payload.getReportId()));
            MDC.put("userId", String.valueOf(payload.getUserId()));
            MDC.put("routingKey", routingKey);
            logger.info("Publishing reporting event with routing key {} for report {}", routingKey, payload.getReportId());

            rabbitTemplate.convertAndSend(
                    ReportingRabbitMQConfig.REPORTING_EVENTS_EXCHANGE,
                    routingKey,
                    jsonPayload,
                    message -> {
                        String correlationId = MDC.get("correlationId");
                        if (correlationId != null && !correlationId.isBlank()) {
                            message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                        }
                        message.getMessageProperties().setHeader("routingKey", routingKey);
                        return message;
                    }
            );

            logger.info("Published reporting event with routing key {} for report {}", routingKey, payload.getReportId());
        } catch (Exception e) {
            logger.warn("Failed to publish reporting event for report {}: {}", payload.getReportId(), e.getMessage());
        } finally {
            MDC.remove("reportId");
            MDC.remove("userId");
            MDC.remove("routingKey");
        }
    }
}
