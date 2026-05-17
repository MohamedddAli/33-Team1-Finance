package com.team33.financetracker.reporting.messaging;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reports/messaging")
public class ReportMessagingHealthController {

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> getMessagingHealth() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("broker", "RabbitMQ");
        return ResponseEntity.ok(response);
    }
}
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class ReportMessagingHealthController {

    private final RabbitTemplate rabbitTemplate;
    private final ReportEventPublisher reportEventPublisher;
    private final ReportEventListener reportEventListener;

    public ReportMessagingHealthController(RabbitTemplate rabbitTemplate,
                                           ReportEventPublisher reportEventPublisher,
                                           ReportEventListener reportEventListener) {
        this.rabbitTemplate = rabbitTemplate;
        this.reportEventPublisher = reportEventPublisher;
        this.reportEventListener = reportEventListener;
    }

    @GetMapping("/api/reports/events/health")
    public ResponseEntity<Map<String, Object>> getReportingEventsHealth() {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("service", "reporting-service");
        response.put("rabbitTemplateConfigured", rabbitTemplate != null);
        response.put("rabbitPublisherConfigured", reportEventPublisher != null);
        response.put("rabbitListenerConfigured", reportEventListener != null);
        response.put("exchange", ReportingRabbitMQConfig.REPORTING_EVENTS_EXCHANGE);
        response.put("queue", ReportingRabbitMQConfig.REPORTING_EVENTS_QUEUE);
        response.put("routingPattern", "report.#");
        response.put("status", "READY");

        return ResponseEntity.ok(response);
    }
}
