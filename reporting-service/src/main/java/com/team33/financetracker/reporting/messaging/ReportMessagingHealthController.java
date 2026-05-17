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
