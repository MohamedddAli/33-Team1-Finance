package com.team33.financetracker.reporting.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReportEventListener {

    private static final Logger logger = LoggerFactory.getLogger(ReportEventListener.class);

    @RabbitListener(queues = ReportingRabbitMQConfig.REPORTING_EVENTS_QUEUE)
    public void handleReportEvent(String payload, Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        try {
            putMessageMdc(message, routingKey);
            logger.info("Consuming {} reporting event", routingKey);
            logger.info("Reporting service received RabbitMQ event: {}", payload);
            logger.info("Processed {} reporting event", routingKey);
        } catch (Exception e) {
            logger.warn("Failed to process reporting RabbitMQ event: {}", e.getMessage());
        } finally {
            MDC.clear();
        }
    }

    private void putMessageMdc(Message message, String routingKey) {
        Object correlationId = message.getMessageProperties().getHeaders().get("X-Correlation-ID");
        if (correlationId == null) {
            correlationId = message.getMessageProperties().getCorrelationId();
        }
        if (correlationId != null) {
            MDC.put("correlationId", String.valueOf(correlationId));
        }
        MDC.put("routingKey", routingKey);
    }
}
