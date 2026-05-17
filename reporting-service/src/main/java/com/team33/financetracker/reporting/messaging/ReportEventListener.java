package com.team33.financetracker.reporting.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReportEventListener {

    private static final Logger logger = LoggerFactory.getLogger(ReportEventListener.class);

    @RabbitListener(queues = ReportingRabbitMQConfig.REPORTING_EVENTS_QUEUE)
    public void handleReportEvent(String message) {
        try {
            logger.info("Reporting service received RabbitMQ event: {}", message);
        } catch (Exception e) {
            logger.warn("Failed to process reporting RabbitMQ event: {}", e.getMessage());
        }
    }
}