package com.team33.financetracker.reporting.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class ReportMessagingHealthControllerTest {

    @Test
    void getMessagingHealth_ReturnsUpStatus() {
        ReportMessagingHealthController controller = new ReportMessagingHealthController();

        ResponseEntity<Map<String, String>> response = controller.getMessagingHealth();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("UP", response.getBody().get("status"));
        assertEquals("RabbitMQ", response.getBody().get("broker"));
    }
}
